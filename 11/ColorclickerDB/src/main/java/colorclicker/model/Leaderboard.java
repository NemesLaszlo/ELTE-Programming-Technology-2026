package colorclicker.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * A ranglista a backendben. A nézet NEM hívja közvetlenül: a backend
 * bejárata a ColorClickerModel, az tartja a Leaderboardot (a tárolóval), és
 * az adja át neki a befejezett játék eredményét. A Leaderboard tudja a
 * ranglista szabályait (milyen név és eredmény fogadható el, hány sor
 * látszik, mi a helyezés), a tárolást a HighScoreRepository-ra bízza, és a
 * nézetnek DTO-kat ad.
 *
 * Itt van a határ a modell és a DTO között: befelé (a tároló felé) a
 * modell megy (save -> new HighScore), kifelé (a nézet felé) a DTO
 * (best -> toDto, a helyezéssel). A nézet így sem az adatbázisról, sem a
 * modellről nem tud.
 *
 * Csomagszintű az osztály és minden tagja: csak a model csomag (a
 * ColorClickerModel és a tesztek) látja. A nézet a colorclicker.view
 * csomagban van, ezért a FORDÍTÓ tiltja meg, hogy hivatkozzon rá (ugyanígy
 * a Dodger Leaderboardja).
 */
class Leaderboard {

    /** A név legnagyobb hossza; egyezik a tábla VARCHAR(50)-ével. */
    static final int MAX_NAME_LENGTH = 50;

    /**
     * Ennyi sor látszik a ranglistán. A backend szabálya, nem a nézeté: a
     * kliens nem kérhet tetszőleges méretű listát. Egy éles API-n sem
     * engedjük, hogy a hívó egy paraméterrel (limit=1000000) az egész
     * táblát lekérje: a lekérdezés költsége és a kiadott adat mennyisége a
     * szerver döntése. Ha egyszer több sor kell, itt változik, a nézethez
     * nem kell nyúlni.
     */
    static final int TOP_LIMIT = 10;

    private final HighScoreRepository repository;

    /**
     * @param repository a tároló (a programban JdbcHighScoreRepository)
     */
    Leaderboard(HighScoreRepository repository) {
        this.repository = repository;
    }

    /**
     * Elment egy eredményt a mostani időponttal.
     *
     * @param name a játékos neve; szóközök nélkül 1..MAX_NAME_LENGTH karakter
     * @param size a tábla mérete
     * @param millis az idő ezredmásodpercben
     * @throws IllegalArgumentException ha a név érvénytelen, vagy a méret /
     * idő nem pozitív
     * @throws StorageException ha a tárolás nem sikerült
     */
    void save(String name, int size, long millis) throws StorageException {
        if (!isValidName(name)) {
            throw new IllegalArgumentException("Invalid name: '" + name + "'");
        }
        if (size <= 0 || millis < 0) {
            throw new IllegalArgumentException("Invalid result: " + size + ", " + millis);
        }
        repository.save(new HighScore(name.strip(), size, millis, LocalDateTime.now()));
    }

    /**
     * A legjobb TOP_LIMIT idő egy táblaméretre a nézetnek: DTO-k,
     * helyezéssel, a legjobbal az elején.
     *
     * @param size a tábla mérete
     * @return a lista, legfeljebb TOP_LIMIT elemű; üres, ha erre a méretre
     * még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    List<HighScoreDto> best(int size) throws StorageException {
        List<HighScore> best = repository.findBest(size, TOP_LIMIT);
        List<HighScoreDto> result = new ArrayList<>();
        for (int i = 0; i < best.size(); i++) {
            result.add(toDto(i + 1, best.get(i)));
        }
        return result;
    }

    /**
     * Modell -> DTO: ami a megjelenítéshez kell, a helyezéssel.
     */
    static HighScoreDto toDto(int rank, HighScore highScore) {
        return new HighScoreDto(rank, highScore.name(), highScore.size(), highScore.millis(), highScore.createdAt());
    }

    /**
     * Elfogadható-e a név: szóközök nélkül 1..MAX_NAME_LENGTH karakter.
     * (Nem az SQL injection elleni védelem: az a tárolóban a
     * PreparedStatement.)
     */
    static boolean isValidName(String name) {
        return name != null && !name.isBlank() && name.strip().length() <= MAX_NAME_LENGTH;
    }

}
