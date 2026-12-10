package flood.model;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A toplista a backenden BELÜL: a GameModel használja, a nézet nem (ezért
 * csomagszintű az osztály, a view csomagból nem is látszik). Tudja a
 * toplista szabályait (milyen név és eredmény fogadható el, mikor születik
 * az eredmény, hány sor van a listán, mi a helyezés), a tárolást a
 * ScoreRepository-ra bízza, és DTO-kat ad vissza, amelyeket a GameModel
 * továbbad a nézetnek.
 *
 * Itt van a határ a modell és a DTO között:
 * - befelé (a tároló felé) a MODELL megy: a GameModel egyszerű értékeket ad
 *   (név, méret, lépésszám, idő – ez utóbbiakat a saját állapotából), a
 *   Leaderboard ebből készíti a Score-t az időponttal;
 * - kifelé (a nézet felé) a DTO: a tároló Score-okat ad, a Leaderboard
 *   ebből készít ScoreDto-t, a helyezéssel kiegészítve (toDto), és ezt a
 *   GameModel adja tovább a nézetnek.
 *
 * A nézet így sem az adatbázisról, sem a Score-ról, sem erről az osztályról
 * nem tud: nem lát SQL-t, kapcsolatot, SQLException-t.
 */
class Leaderboard {

    /** A toplistán ennyi eredmény jelenik meg (méretenként). */
    static final int TOP_LIMIT = 10;

    /** A név legfeljebb ennyi karakter lehet (az adatbázis is ellenőrzi). */
    static final int MAX_NAME_LENGTH = 30;

    /**
     * Az engedélyezett név: 1–30 karakter, csak betű (ékezetes is), számjegy,
     * szóköz és a . _ ' - jelek.
     *
     * Miért fehérlista (mit engedünk), és nem feketelista (mit tiltunk)?
     * Egyszerűbb és biztonságosabb. Két dolgot is kivéd:
     * - furcsa vezérlőkaraktereket, sortöréseket a toplistán;
     * - a Swing HTML-megjelenítését: egy "<html>…" kezdetű szöveget a JLabel
     *   és a JTable cellája HTML-ként rajzolna ki. '<' nélkül ez nem fordulhat
     *   elő.
     * Az SQL injection ellen NEM ez véd, hanem a tárolóban a
     * PreparedStatement – az aposztróf (O'Neil) ezért nyugodtan megengedett.
     */
    private static final Pattern NAME_PATTERN =
            Pattern.compile("[\\p{L}\\p{N} ._'-]{1," + MAX_NAME_LENGTH + "}");

    private final ScoreRepository repository;

    /**
     * @param repository a tároló (a programban persistence.JdbcScoreRepository)
     */
    Leaderboard(ScoreRepository repository) {
        this.repository = repository;
    }

    /**
     * Elment egy eredményt a mostani időponttal (másodpercre kerekítve). A
     * GameModel egyszerű értékeket ad; a modellt (Score) a Leaderboard
     * készíti belőlük, a név elején és végén lévő szóközök nélkül.
     *
     * @param name    a játékos neve (lásd isValidName)
     * @param size    a tábla mérete
     * @param steps   a lépések száma, nem negatív
     * @param seconds a játék hossza másodpercben, nem negatív
     * @throws IllegalArgumentException ha a név vagy az eredmény érvénytelen
     * @throws StorageException         ha a tárolás nem sikerült
     */
    void save(String name, BoardSize size, int steps, int seconds) throws StorageException {
        if (!isValidName(name)) {
            throw new IllegalArgumentException("Invalid name: " + name);
        }
        if (size == null || steps < 0 || seconds < 0) {
            throw new IllegalArgumentException("Invalid result: " + size + ", " + steps + ", " + seconds);
        }
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        repository.save(new Score(name.strip(), size.getN(), steps, seconds, now));
    }

    /**
     * Az adott méretű tábla TOP_LIMIT legjobb eredménye: DTO-k,
     * helyezéssel, a legjobbal az elején.
     *
     * @param size a tábla mérete
     * @return a lista; üres, ha még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    List<ScoreDto> top(BoardSize size) throws StorageException {
        List<Score> best = repository.findTop(size.getN(), TOP_LIMIT);
        List<ScoreDto> result = new ArrayList<>();
        for (int i = 0; i < best.size(); i++) {
            result.add(toDto(i + 1, best.get(i)));
        }
        return result;
    }

    /**
     * Modell -> DTO: ami a megjelenítéshez kell, a helyezéssel.
     *
     * @param rank  a helyezés, 1-től
     * @param score az eredmény
     * @return a nézetnek szánt DTO
     */
    static ScoreDto toDto(int rank, Score score) {
        return new ScoreDto(rank, score.name(), score.steps(), score.seconds(), score.playedAt());
    }

    /**
     * Elfogadható-e a név (a szóközök levágása után). A nézet a
     * GameModel.isValidName-en keresztül ezzel ellenőriz, mielőtt menteni
     * próbálna, hogy a felhasználó értelmes üzenetet kapjon, ne kivételt.
     *
     * @param name a vizsgált név
     * @return true, ha a név megfelel a szabálynak
     */
    static boolean isValidName(String name) {
        return name != null && NAME_PATTERN.matcher(name.strip()).matches();
    }

}
