package coloringchess.model;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A toplista a backenden BELÜL: a GameModel használja, a nézet nem (ezért
 * csomagszintű az osztály, a view csomagból nem is látszik). Tudja a
 * toplista szabályait (milyen név fogadható el, hány sor van a listán, mi a
 * helyezés), a tárolást a ScoreRepository-ra bízza, és DTO-kat ad vissza,
 * amelyeket a GameModel továbbad a nézetnek.
 *
 * Itt van a határ a modell és a DTO között:
 * - befelé (a tároló felé) a GameModel csak a győztes nevét adja, a
 *   Leaderboard ellenőrzi, és a tárolóval eggyel megnöveli a pontszámát;
 * - kifelé (a nézet felé) a DTO: a tároló Score-okat ad, a Leaderboard
 *   ebből készít ScoreDto-t, a helyezéssel kiegészítve (toDto), és ezt a
 *   GameModel adja tovább a nézetnek.
 *
 * A nézet így sem az adatbázisról, sem a Score-ról, sem erről az osztályról
 * nem tud: nem lát SQL-t, kapcsolatot, SQLException-t.
 */
class Leaderboard {

    /** A toplistán ennyi játékos jelenik meg. */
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
     * Eggyel megnöveli a játékos pontszámát, a név elején és végén lévő
     * szóközök nélkül.
     *
     * @param name a győztes neve (lásd isValidName)
     * @throws IllegalArgumentException ha a név érvénytelen
     * @throws StorageException         ha a tárolás nem sikerült
     */
    void addWin(String name) throws StorageException {
        if (!isValidName(name)) {
            throw new IllegalArgumentException("Invalid name: " + name);
        }
        repository.addWin(name.strip());
    }

    /**
     * A TOP_LIMIT legtöbbet nyert játékos: DTO-k, helyezéssel, a legjobbal
     * az elején.
     *
     * @return a lista; üres, ha még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    List<ScoreDto> top() throws StorageException {
        List<Score> best = repository.findTop(TOP_LIMIT);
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
     * @param score a játékos pontszáma
     * @return a nézetnek szánt DTO
     */
    static ScoreDto toDto(int rank, Score score) {
        return new ScoreDto(rank, score.name(), score.wins());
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
