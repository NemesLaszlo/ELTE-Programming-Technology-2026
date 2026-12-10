package flood.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import flood.model.Score;
import flood.model.ScoreRepository;
import flood.model.StorageException;

/**
 * A PERZISZTENCIA réteg: a toplista tárolója SQLite adatbázisban, JDBC-vel.
 * Ez az EGYETLEN osztály, amelyik SQL-t tartalmaz és az adatbázissal
 * beszél. Kifelé a modell ScoreRepository interfészét mutatja: a modellt
 * (Score) kapja és adja, a hibát StorageException-ként jelzi. A nézet nem
 * hívja, és nem is ismeri: a main hozza létre, és a GameModel-nek adja át,
 * a backenden belül a Leaderboard használja.
 *
 * Miért SQLite? Nem kell hozzá szerver, felhasználó, jelszó: az adatbázis
 * egyetlen fájl (pl. flood.db), amit a JDBC-meghajtó első csatlakozáskor
 * magától létrehoz. A táblát a program hozza létre (CREATE TABLE IF NOT
 * EXISTS), így semmit nem kell előre beállítani. A JDBC-s kód ugyanaz, mint
 * MySQL-nél, csak az URL más:
 *   MySQL:  jdbc:mysql://localhost:3306/adatbazis
 *   SQLite: jdbc:sqlite:flood.db
 *
 * Minden művelet SAJÁT kapcsolatot nyit és zár (try-with-resources). Egy
 * asztali programnak ez bőven elég, és nincs "beragadt" kapcsolat, amit
 * kilépéskor külön le kellene zárni.
 */
public final class JdbcScoreRepository implements ScoreRepository {

    /**
     * A tábla létrehozása, ha még nincs.
     *
     * A tábla neve az alkalmazás nevével kezdődik (flood_scores): MySQL-nél egy
     * adatbázisban (progtech) több program táblái is lehetnek, és egy
     * általános "scores" név ütközne egy másik program azonos nevű, de más
     * oszlopú táblájával. Az élesben is bevett szokás: közös adatbázisban
     * alkalmazásonként egyedi (előtagos) táblanév, vagy alkalmazásonként
     * külön séma.
     *
     * A CHECK megszorítások az utolsó védvonal: ha a Java oldali ellenőrzés
     * (Leaderboard.save) valamiért elmaradna, az adatbázis akkor sem fogad el
     * hibás sort (pl. üres vagy túl hosszú nevet, 7-es táblaméretet, negatív
     * lépésszámot). (Az SQLite a típust magától nem kényszeríti ki, ezért is
     * hasznos itt a CHECK.)
     */
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS flood_scores (
                id         INTEGER   PRIMARY KEY AUTOINCREMENT,
                name       TEXT      NOT NULL CHECK (length(name) BETWEEN 1 AND 30),
                board_size INTEGER   NOT NULL CHECK (board_size IN (6, 10, 14)),
                steps      INTEGER   NOT NULL CHECK (steps >= 0),
                seconds    INTEGER   NOT NULL CHECK (seconds >= 0),
                played_at  TIMESTAMP NOT NULL
            )""";

    private static final String INSERT_SCORE =
            "INSERT INTO flood_scores (name, board_size, steps, seconds, played_at) VALUES (?, ?, ?, ?, ?)";

    /**
     * Az adott méretű tábla legjobb eredményei: kevesebb lépés a jobb,
     * egyenlő lépésszámnál a gyorsabb, végül a korábbi.
     */
    private static final String SELECT_TOP = """
            SELECT name, board_size, steps, seconds, played_at
              FROM flood_scores
             WHERE board_size = ?
             ORDER BY steps ASC, seconds ASC, id ASC
             LIMIT ?""";

    private final String url;
    private boolean tableChecked;

    /**
     * Az adott fájlban lévő adatbázist használja. A fájl (és benne a tábla)
     * az első műveletkor jön létre, ha még nincs.
     *
     * @param dbFile az adatbázisfájl útvonala, pl. "flood.db"
     */
    public JdbcScoreRepository(String dbFile) {
        this.url = "jdbc:sqlite:" + dbFile;
    }

    /**
     * Elment egy eredményt.
     *
     * SQL injection elleni védelem: PreparedStatement, a felhasználótól
     * érkező értékek "?" paraméterként mennek az adatbázishoz, és SOHA nem
     * kerülnek bele az SQL szövegébe. Így a névben lévő aposztróf
     * (pl. "O'Neil") sem rontja el a parancsot. Rossz példa, ilyet ne:
     *   "INSERT ... VALUES ('" + name + "', ...)"
     *
     * @param score a mentendő eredmény
     * @throws StorageException ha a mentés nem sikerül (pl. egy CHECK nem teljesül)
     */
    @Override
    public void save(Score score) throws StorageException {
        try (Connection connection = connect();
             PreparedStatement insert = connection.prepareStatement(INSERT_SCORE)) {
            insert.setString(1, score.name());
            insert.setInt(2, score.boardSize());
            insert.setInt(3, score.steps());
            insert.setInt(4, score.seconds());
            insert.setTimestamp(5, Timestamp.valueOf(score.playedAt()));
            insert.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Could not save the score: " + e.getMessage(), e);
        }
    }

    /**
     * Az adott méretű tábla legjobb eredményei, a legjobb elöl. A
     * sorrendezést és a levágást az adatbázis végzi (ORDER BY, LIMIT).
     *
     * @param boardSize a tábla oldalhossza
     * @param limit     legfeljebb ennyi eredmény
     * @return a legjobb eredmények (lehet üres lista)
     * @throws StorageException ha a lekérdezés nem sikerül
     */
    @Override
    public List<Score> findTop(int boardSize, int limit) throws StorageException {
        List<Score> result = new ArrayList<>();
        try (Connection connection = connect();
             PreparedStatement select = connection.prepareStatement(SELECT_TOP)) {
            select.setInt(1, boardSize);
            select.setInt(2, limit);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    result.add(new Score(
                            rows.getString("name"),
                            rows.getInt("board_size"),
                            rows.getInt("steps"),
                            rows.getInt("seconds"),
                            rows.getTimestamp("played_at").toLocalDateTime()));
                }
            }
        } catch (SQLException e) {
            throw new StorageException("Could not load the high scores: " + e.getMessage(), e);
        }
        return result;
    }

    /**
     * Új kapcsolat, és az első alkalommal a tábla létrehozása, ha még nincs.
     */
    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        if (!tableChecked) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(CREATE_TABLE);
                tableChecked = true;
            } catch (SQLException e) {
                connection.close();
                throw e;
            }
        }
        return connection;
    }
}
