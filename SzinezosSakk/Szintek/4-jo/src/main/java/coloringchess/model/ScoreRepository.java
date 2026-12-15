package coloringchess.model;

import java.util.List;

/**
 * A toplista tárolója: amit a backend (a GameModel belsejében a Leaderboard)
 * a tárolástól elvár. Interfész, mert a backendnek mindegy, HOGYAN
 * tárolódnak a pontszámok: a program SQLite-ban
 * (persistence.JdbcScoreRepository), de ugyanígy lehetne MySQL vagy akár
 * egy memóriabeli lista is. Hogy melyik, azt a GameModel konstruktora kapja
 * meg, a main adja át.
 *
 * A metódusok egyszerű értékeket, illetve a MODELLT (Score) kapják és adják;
 * SQL-t, kapcsolatot, táblát a hívó nem lát. A nézetnek szánt DTO-t nem itt,
 * hanem a Leaderboardban készítjük.
 */
public interface ScoreRepository {

    /**
     * Eggyel megnöveli a játékos pontszámát (a győzelmei számát). Ha a
     * játékos még nincs a listán, 1 ponttal felveszi.
     *
     * @param name a játékos neve (már ellenőrzött)
     * @throws StorageException ha a tárolás nem sikerült
     */
    void addWin(String name) throws StorageException;

    /**
     * A legtöbbet nyert játékosok: több győzelem a jobb, egyenlőségnél név
     * szerint ábécérendben.
     *
     * @param limit legfeljebb ennyi játékos
     * @return a lista, a legjobbal az elején; üres, ha még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    List<Score> findTop(int limit) throws StorageException;

}
