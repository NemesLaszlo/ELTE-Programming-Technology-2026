package coloringchess.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import coloringchess.model.Score;
import coloringchess.model.ScoreRepository;
import coloringchess.model.StorageException;

/**
 * A PERZISZTENCIA réteg: a toplista tárolója SQLite adatbázisban, JDBC-vel.
 * Ez az EGYETLEN osztály, amelyik SQL-t tartalmaz és az adatbázissal
 * beszél. Kifelé a modell ScoreRepository interfészét mutatja: egyszerű
 * értékeket és a modellt (Score) kapja és adja, a hibát StorageException-ként
 * jelzi. A nézet nem hívja, és nem is ismeri: a main hozza létre, és a
 * GameModel-nek adja át, a backenden belül a Leaderboard használja.
 *
 * Miért SQLite? Nem kell hozzá szerver, felhasználó, jelszó: az adatbázis
 * egyetlen fájl (pl. coloringchess.db), amit a JDBC-meghajtó első
 * csatlakozáskor magától létrehoz. A táblát a program hozza létre (CREATE
 * TABLE IF NOT EXISTS), így semmit nem kell előre beállítani. A JDBC-s kód
 * ugyanaz, mint MySQL-nél, csak az URL más:
 *   MySQL:  jdbc:mysql://localhost:3306/adatbazis
 *   SQLite: jdbc:sqlite:coloringchess.db
 *
 * Minden művelet SAJÁT kapcsolatot nyit és zár (try-with-resources). Egy
 * asztali programnak ez bőven elég, és nincs "beragadt" kapcsolat, amit
 * kilépéskor külön le kellene zárni.
 */
public final class JdbcScoreRepository implements ScoreRepository {

    /**
     * A tábla létrehozása, ha még nincs. Játékosonként EGY sor: a név és a
     * győzelmek száma (a pontszám).
     *
     * A tábla neve az alkalmazás nevével kezdődik (coloringchess_scores):
     * MySQL-nél egy adatbázisban (progtech) több program táblái is lehetnek,
     * és egy általános "scores" név ütközne egy másik program azonos nevű, de
     * más oszlopú táblájával.
     *
     * A név UNIQUE: egy játékos csak egyszer szerepelhet. A COLLATE NOCASE
     * miatt az "Anna" és az "anna" ugyanaz a játékos (a MySQL alapból is így
     * hasonlít). A CHECK megszorítások az utolsó védvonal: ha a Java oldali
     * ellenőrzés (Leaderboard.addWin) valamiért elmaradna, az adatbázis akkor
     * sem fogad el hibás sort (pl. üres vagy túl hosszú nevet).
     */
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS coloringchess_scores (
                id   INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT    NOT NULL UNIQUE COLLATE NOCASE CHECK (length(name) BETWEEN 1 AND 30),
                wins INTEGER NOT NULL CHECK (wins >= 1)
            )""";

    /** A meglévő játékos pontszáma eggyel nő. */
    private static final String ADD_WIN =
            "UPDATE coloringchess_scores SET wins = wins + 1 WHERE name = ?";

    /** Új játékos az első győzelmével. */
    private static final String INSERT_PLAYER =
            "INSERT INTO coloringchess_scores (name, wins) VALUES (?, 1)";

    /** A legtöbbet nyert játékosok; egyenlőségnél ábécérendben. */
    private static final String SELECT_TOP = """
            SELECT name, wins
              FROM coloringchess_scores
             ORDER BY wins DESC, name ASC
             LIMIT ?""";

    private final String url;
    private boolean tableChecked;

    /**
     * Az adott fájlban lévő adatbázist használja. A fájl (és benne a tábla)
     * az első műveletkor jön létre, ha még nincs.
     *
     * @param dbFile az adatbázisfájl útvonala, pl. "coloringchess.db"
     */
    public JdbcScoreRepository(String dbFile) {
        this.url = "jdbc:sqlite:" + dbFile;
    }

    /**
     * Eggyel megnöveli a játékos pontszámát: előbb megpróbálja a meglévő
     * sorát növelni (UPDATE), és ha nincs ilyen sor (0 sor változott),
     * felveszi 1 ponttal (INSERT). Ez a két utasítás minden adatbázisban
     * ugyanígy működik; az egy utasításos változat ("upsert") adatbázisonként
     * más: SQLite-ban INSERT ... ON CONFLICT (name) DO UPDATE, MySQL-ben
     * INSERT ... ON DUPLICATE KEY UPDATE.
     *
     * SQL injection elleni védelem: PreparedStatement, a felhasználótól
     * érkező név "?" paraméterként megy az adatbázishoz, és SOHA nem kerül
     * bele az SQL szövegébe. Így a névben lévő aposztróf (pl. "O'Neil") sem
     * rontja el a parancsot. Rossz példa, ilyet ne:
     *   "UPDATE ... WHERE name = '" + name + "'"
     *
     * @param name a győztes neve
     * @throws StorageException ha a mentés nem sikerül (pl. egy CHECK nem teljesül)
     */
    @Override
    public void addWin(String name) throws StorageException {
        try (Connection connection = connect();
             PreparedStatement update = connection.prepareStatement(ADD_WIN)) {
            update.setString(1, name);
            if (update.executeUpdate() == 0) {
                try (PreparedStatement insert = connection.prepareStatement(INSERT_PLAYER)) {
                    insert.setString(1, name);
                    insert.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new StorageException("Could not save the score: " + e.getMessage(), e);
        }
    }

    /**
     * A legtöbbet nyert játékosok, a legjobb elöl. A sorrendezést és a
     * levágást az adatbázis végzi (ORDER BY, LIMIT).
     *
     * @param limit legfeljebb ennyi játékos
     * @return a legjobbak (lehet üres lista)
     * @throws StorageException ha a lekérdezés nem sikerül
     */
    @Override
    public List<Score> findTop(int limit) throws StorageException {
        List<Score> result = new ArrayList<>();
        try (Connection connection = connect();
             PreparedStatement select = connection.prepareStatement(SELECT_TOP)) {
            select.setInt(1, limit);
            try (ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    result.add(new Score(rows.getString("name"), rows.getInt("wins")));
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
