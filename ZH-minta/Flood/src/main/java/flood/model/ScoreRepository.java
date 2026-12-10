package flood.model;

import java.util.List;

/**
 * A toplista tárolója: amit a backend (a GameModel belsejében a Leaderboard)
 * a tárolástól elvár. Interfész, mert a backendnek mindegy, HOGYAN
 * tárolódnak az eredmények: a program SQLite-ban
 * (persistence.JdbcScoreRepository), de ugyanígy lehetne MySQL vagy akár
 * egy memóriabeli lista is. Hogy melyik, azt a GameModel konstruktora kapja
 * meg, a main adja át.
 *
 * A metódusok a MODELLT (Score) kapják és adják; SQL-t, kapcsolatot,
 * táblát a hívó nem lát. A nézetnek szánt DTO-t nem itt, hanem a
 * Leaderboardban készítjük.
 */
public interface ScoreRepository {

    /**
     * Eltárol egy eredményt.
     *
     * @param score az eredmény
     * @throws StorageException ha a tárolás nem sikerült
     */
    void save(Score score) throws StorageException;

    /**
     * Az adott méretű tábla legjobb eredményei: kevesebb lépés a jobb,
     * egyenlő lépésszámnál a rövidebb idő, végül a korábbi.
     *
     * @param boardSize a tábla oldalhossza
     * @param limit     legfeljebb ennyi eredmény
     * @return a lista, a legjobb eredménnyel az elején; üres, ha még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    List<Score> findTop(int boardSize, int limit) throws StorageException;

}
