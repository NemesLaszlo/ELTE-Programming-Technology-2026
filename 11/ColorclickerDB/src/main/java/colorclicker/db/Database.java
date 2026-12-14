package colorclicker.db;

/**
 * Az adatbázis-kapcsolat adatai egy helyen. Csak itt kell átírni valamit,
 * ha SQLite helyett a Dockerben futó MySQL-t használjuk: a program többi
 * része (JdbcHighScoreRepository, a backend: ColorClickerModel és
 * Leaderboard, a nézet) mindkettővel ugyanaz. A db csomagban van, és csak
 * a JdbcHighScoreRepository használja; a nézet (colorclicker.view) és a
 * backend (colorclicker.model) nem hivatkozik rá. A MySQL progtech
 * adatbázisát több alkalmazás is használja, ezért a tábla neve egyedi
 * (colorclicker_results, ld. JdbcHighScoreRepository). Ugyanaz az osztály,
 * mint a 10. heti HighScores és a Dodger projektben.
 *
 * Ez az osztály csak az adatokat tartja, kapcsolatot nem nyit: azt a
 * JdbcHighScoreRepository teszi, ezekkel az adatokkal, minden művelethez
 * külön (try-with-resources). Így a kapcsolat megnyitása és lezárása
 * egyetlen osztályban van.
 */
public final class Database {

    // ----- SQLite (alapértelmezett) -----
    // Az adatbázis egyetlen fájl a projekt mappájában (ahonnan a programot
    // indítjuk). Nem kell hozzá szerver, felhasználó, jelszó. Ha a fájl nem
    // létezik, a driver létrehozza.
    public static final String URL = "jdbc:sqlite:colorclicker.db";
    public static final String USER = null;
    public static final String PASSWORD = null;

    // ----- MySQL (Docker) -----
    // Ha fut a progtech-mysql konténer (ld. compose.yaml és a README), a fenti
    // három sort kommentezzük ki, ezeket pedig vegyük elő. A felhasználó, a
    // jelszó és az adatbázis neve a konténer indításakor megadott
    // MYSQL_USER / MYSQL_PASSWORD / MYSQL_DATABASE értéke: parancssorból a
    // "docker inspect progtech-mysql", a Docker Desktopban a konténer
    // Inspect fülén (Environment) olvasható ki; a port a "docker ps"
    // PORTS oszlopában (3306->3306).
    // public static final String URL = "jdbc:mysql://localhost:3306/progtech";
    // public static final String USER = "progtech";
    // public static final String PASSWORD = "progtech";

    private Database() {
    }

}
