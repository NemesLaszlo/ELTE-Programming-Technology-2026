package colorclicker.model;

import java.util.List;

/**
 * A ranglista tárolója: amit a backend (ColorClickerModel, benne a
 * Leaderboard) a tárolástól elvár. Interfész: a programban a JDBC-s
 * változat (colorclicker.db.JdbcHighScoreRepository, a main adja a
 * ColorClickerModel konstruktorának), a tesztekben egy memóriabeli lista
 * (InMemoryHighScoreRepository) valósítja meg. A modellt (HighScore)
 * kapja és adja; a nézetnek szánt DTO a Leaderboardban készül.
 *
 * Az interfész a model csomagban van, a megvalósítás a db csomagban: a
 * függőség a db felől mutat a model felé (a db ismeri a modellt, a modell
 * nem ismeri a db-t). Ezért public. A limit itt paraméter, mert a tároló
 * általános; hogy a ranglistán hány sor látszik, azt a Leaderboard dönti
 * el (TOP_LIMIT), a nézet nem.
 */
public interface HighScoreRepository {

    /**
     * Eltárol egy eredményt.
     *
     * @param highScore az eredmény
     * @throws StorageException ha a tárolás nem sikerült
     */
    void save(HighScore highScore) throws StorageException;

    /**
     * A legjobb idők egy táblaméretre: a legkisebb idő elöl, azonos időnél
     * a korábbi előrébb.
     *
     * @param size a tábla mérete
     * @param limit legfeljebb ennyi eredmény
     * @return a lista; üres, ha erre a méretre még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    List<HighScore> findBest(int size, int limit) throws StorageException;

    /**
     * Minden eredményt töröl.
     *
     * @throws StorageException ha a törlés nem sikerült
     */
    void deleteAll() throws StorageException;

}
