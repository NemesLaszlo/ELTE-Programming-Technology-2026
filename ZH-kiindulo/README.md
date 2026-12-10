# Kiinduló projekt a félév végi géptermi ZH-hoz

Ez egy **üres, de minden beállítással kész Maven-projekt** a ZH-hoz. NetBeansben, IntelliJ IDEA-ban és VS Code-ban is **beállítás nélkül** megnyitható és futtatható, Windowson, macOS-en és Linuxon is; fordításkor nem ad sem hibát, sem figyelmeztetést. A `pom.xml` már tartalmazza az **SQLite** és a **MySQL** JDBC-meghajtóját is, így bármelyik adatbázist választod, csak a kódot kell megírnod.

A ZH elején semmit nem kell telepíteni vagy beállítani a JDK-n és az IDE-n kívül: megnyitod, elindítod, és már a feladattal foglalkozhatsz. Ez a leírás azt magyarázza el, **mi van a projektben, mire jó, és miért így van**, hogy ha valami mégsem úgy működik, tudd, hol keresd.

**Tartalom**

1. [Gyorsindítás](#1-gyorsindítás)
2. [Mi van a projektben?](#2-mi-van-a-projektben)
3. [A pom.xml részletesen](#3-a-pomxml-részletesen)
4. [Az IDE-beállítások, és miért vannak benne](#4-az-ide-beállítások-és-miért-vannak-benne)
5. [Javasolt szerkezet: nézet, modell, perzisztencia](#5-javasolt-szerkezet-nézet-modell-perzisztencia)
6. [Adatbázis: SQLite vagy MySQL](#6-adatbázis-sqlite-vagy-mysql)
7. [Figyelmeztetésmentes Swing-kód](#7-figyelmeztetésmentes-swing-kód)
8. [Átnevezés](#8-átnevezés)
9. [Internet nélkül: a JDBC-meghajtók jarjaival](#9-internet-nélkül-a-jdbc-meghajtók-jarjaival)
10. [Hibaelhárítás](#10-hibaelhárítás)

---

## 1. Gyorsindítás

**JDK 21 vagy újabb** kell (pl. 21 vagy 25). Mindig **ezt a mappát** nyisd meg (ahol a `pom.xml` van), ne a fölötte lévőt.

| IDE | Megnyitás | Futtatás |
|---|---|---|
| **NetBeans** | *File ▸ Open Project* → ez a mappa | *Run* (F6) |
| **IntelliJ IDEA** | *File ▸ Open* → ez a mappa → *Trust Project* | a felső eszköztáron a **Game** konfiguráció, *Run* (Shift+F10) |
| **VS Code** | *File ▸ Open Folder…* → ez a mappa; ha kéri, telepítsd az *Extension Pack for Java*-t | *Run ▸ Run Without Debugging* (Ctrl+F5), a **Game** beállítás |
| **parancssor** | ebben a mappában | `mvn compile exec:java` |

Ha minden rendben van, megnyílik egy üres, 400 × 400-as ablak **Game** címmel. Innen indulsz: a `src/main/java/game/Game.java` a program belépési pontja.

Az első megnyitáskor a Maven letölti a függőségeket (a két JDBC-meghajtót és a Maven pluginjait) a saját gyorsítótárába (a felhasználói mappában a `.m2` mappába), ez fél-egy perc lehet, és internet kell hozzá. Később már onnan veszi őket, internet nélkül is. **Ha van internet a ZH előtt, nyisd meg és futtasd egyszer a projektet:** utána a gépen minden megvan, és a ZH alatt internet nélkül is működik. Ha nincs internet, és a gépen sincsenek meg a Maven fájljai, a projekt a `jdbc-meghajtok` mappa jarjaival Maven nélkül is használható (ld. [9. fejezet](#9-internet-nélkül-a-jdbc-meghajtók-jarjaival)).

---

## 2. Mi van a projektben?

```
ZH-kiindulo/
├── pom.xml                     a projekt leírása: Java-verzió, JDBC-meghajtók, pluginok
├── nbactions.xml               NetBeans: mit csináljon a Run (F6), a Debug és a Profile
├── .run/Game.run.xml           IntelliJ IDEA: a "Game" futtatási konfiguráció
├── .vscode/                    VS Code
│   ├── launch.json             a "Game" futtatási beállítás
│   ├── settings.json           a pom.xml változásainak automatikus átvétele, JVM-kapcsoló
│   └── extensions.json         a Java-bővítménycsomag ajánlása
├── .mvn/jvm.config             JVM-kapcsoló az "mvn exec:java"-hoz
├── .gitattributes              egységes sorvégek (LF) minden rendszeren
├── .gitignore                  a build kimenete, az adatbázisfájl és a gépfüggő IDE-fájlok kizárása
├── mysql-elokeszites.sql       csak MySQL-hez, Docker nélkül: adatbázis és felhasználó létrehozása
├── jdbc-meghajtok/             a két JDBC-meghajtó jarja, internet nélküli munkához (ld. 9. fejezet)
│   ├── sqlite-jdbc-3.55.0.0.jar
│   └── mysql-connector-j-26.10.0.jar
├── README.md, README.pdf       ez a leírás
└── src/main/java/game/
    ├── Game.java               main: üres ablak, innen indulj
    ├── model/package-info.java        MODELL (backend): szabályok, állapot, toplista
    ├── view/package-info.java         NÉZET: Swing felület
    └── persistence/package-info.java  PERZISZTENCIA: JDBC, SQL
```

A három csomag (`model`, `view`, `persistence`) **üres**, csak egy-egy `package-info.java` van bennük, amely leírja, mi kerül oda. Azért vannak előre létrehozva, hogy a szerkezet már az első perctől adott legyen (ld. [5. fejezet](#5-javasolt-szerkezet-nézet-modell-perzisztencia)). A `package-info.java` a Java szabványos helye egy csomag leírásának; nyugodtan hagyd benne vagy töröld, a működésre nincs hatása.

**Tesztek nincsenek**, és nem is kell írni: a ZH-n a feladatot kell megoldani. (Ha mégis szeretnél, a `src/test/java` mappába tehetsz JUnit-teszteket, ehhez a `pom.xml`-be a JUnit-függőség is kell.)

---

## 3. A pom.xml részletesen

A `pom.xml` (*Project Object Model*) a Maven projektleírása. Mindhárom IDE ebből tudja, milyen Java-verzióval fordítson, milyen könyvtárak kellenek, és hol a forráskód; ezért nem kell az IDE-ben semmit beállítani. Az egyes részek, és hogy miért vannak benne:

| Rész | Mit csinál | Miért így |
|---|---|---|
| `maven.compiler.release` = `21` | a nyelvi szint: Java 21 | ez a **minimum**; a projekt minden újabb JDK-n (25, …) is fordul és fut. Fix szám, nem a futó JDK-ból számolt érték, mert az IntelliJ a `pom.xml` importálásakor a saját JVM-je szerint értelmezné, ami eltérhet a projekt JDK-jától |
| `maven-enforcer-plugin` | ellenőrzi, hogy a JDK legalább 21-es | régebbi JDK-val érthető üzenettel áll le (*A projekthez JDK 21 vagy újabb kell.*), nem egy rejtélyes fordítási hibával |
| `sqlite-jdbc` függőség | az SQLite JDBC-meghajtója | egyetlen jar, nincs további függősége; az adatbázis egy fájl, szerver nem kell |
| `mysql-connector-j` függőség | a MySQL JDBC-meghajtója | ha egy futó MySQL-szervert (pl. Docker-konténert) használsz; az XAMPP MariaDB-jével is működik |
| `maven-compiler-plugin`, `-Xlint:all,-serial,-this-escape` | minden fordítói figyelmeztetést kér, kettő kivételével | a figyelmeztetések sokszor valódi hibát jeleznek (pl. nyers típus, elmaradt `@Override`), érdemes látni őket. A két kivétel az `extends JFrame` / `JPanel` / `JDialog` miatt mindig előjönne, és itt nem hiba (ld. [7. fejezet](#7-figyelmeztetésmentes-swing-kód)) |
| `exec-maven-plugin`, `exec.mainClass` = `game.Game` | parancssori futtatás: `mvn compile exec:java` | a főosztály egy helyen van megadva; a NetBeans beállítása is ezt a pluginot használja |
| `maven-clean-`, `-resources-`, `-surefire-`, `-jar-`, `-install-plugin` | a Maven alap pluginjai, rögzített verzióval | ha a verzió nincs megadva, a Maven a saját beépített, gyakran régi verzióját használja, és figyelmeztet; így a build mindenhol ugyanaz, és nincs `[WARNING]` |
| `project.build.sourceEncoding` = `UTF-8` | a forrásfájlok kódolása | az ékezetes megjegyzések minden rendszeren ugyanúgy fordulnak (Windowson enélkül a rendszer kódlapja lenne az alapértelmezés) |

A meghajtók verziói a Maven Central legfrissebbjei a projekt készítésekor. Nem kell egyiket sem kivenni: amelyiket nem használod, az csak egy jar a classpathon, nem zavar.

---

## 4. Az IDE-beállítások, és miért vannak benne

Egy Maven-projektet mindhárom IDE meg tud nyitni a `pom.xml` alapján, de a **futtatáshoz** mindegyik kitalálja magának, melyik osztály a főosztály és milyen JVM-kapcsolókkal induljon. Ez nem mindig sikerül (pl. a NetBeans első *Run*-nál rákérdez, az IntelliJ nem hoz létre konfigurációt), ezért a projektben mindhárom IDE-hez kész futtatási beállítás van. Mindegyik ugyanazt csinálja: elindítja a `game.Game` osztályt, a projekt mappájával mint munkakönyvtárral, és az `--enable-native-access=ALL-UNNAMED` kapcsolóval.

| Fájl | IDE | Mit állít be |
|---|---|---|
| `nbactions.xml` | NetBeans | a *Run*, *Debug* és *Profile* parancs a `game.Game`-et indítja, az `exec-maven-plugin`-nal; a `java` helyére a projekthez beállított JDK kerül |
| `.run/Game.run.xml` | IntelliJ IDEA | a **Game** futtatási konfiguráció; az IntelliJ a `.run/` mappából magától betölti |
| `.vscode/launch.json` | VS Code | a **Game** indítási beállítás (`F5` / `Ctrl+F5`) |
| `.vscode/settings.json` | VS Code | a `pom.xml` változásait magától átveszi (nem kérdez rá minden módosításnál); a JVM-kapcsoló a `main` fölötti *Run* feliratra is érvényes |
| `.vscode/extensions.json` | VS Code | megnyitáskor felajánlja a Java-bővítménycsomagot, ha még nincs telepítve |
| `.mvn/jvm.config` | parancssor | a JVM-kapcsoló az `mvn compile exec:java`-hoz (a Maven ugyanabban a JVM-ben futtatja a programot) |

**Miért kell az `--enable-native-access=ALL-UNNAMED`?** Az SQLite-meghajtó egy natív (C nyelvű) könyvtárat tölt be, mert maga az SQLite is C-ben készült. A JDK 22-től a Java figyelmeztet, ha egy könyvtár natív kódot tölt be, és ezt nem engedélyeztük (*WARNING: A restricted method in java.lang.System has been called …*). A kapcsoló ezt engedélyezi; a JDK 21 is elfogadja, a MySQL-meghajtónak nem kell, de nem is zavarja.

**Miért a projekt mappája a munkakönyvtár?** Az SQLite-adatbázis (pl. `game.db`) a munkakönyvtárba kerül, ha relatív úttal adod meg. Így mindhárom IDE-ben ugyanoda, a projekt mappájába kerül, és nem kell keresgélni.

**Mit nem tartalmaz a projekt, és miért?** Az IDE-k saját, gépfüggő fájljait (`.idea/`, `nbproject/private/`, `.classpath`, `.project`, `.settings/`) nem: ezeket az IDE a `pom.xml`-ből magától létrehozza, és a gép JDK-jának útvonalát tartalmazzák, ami minden gépen más. A `.gitignore` ezért ki is zárja őket, a build kimenetével (`target/`) és az adatbázisfájllal (`*.db`) együtt.

**`.gitattributes`:** minden szövegfájl LF sorvéggel kerül a repóba. Enélkül egy Windowson módosított fájl minden sora megváltozottnak látszana macOS-en és Linuxon.

---

## 5. Javasolt szerkezet: nézet, modell, perzisztencia

A ZH szintjei egymásra épülnek. Az elégségeshez elég egyetlen ablakosztály, a közepestől viszont a **Model-View** szerkezet kötelező, a jótól pedig az adatbázis is külön réteg. Érdemes ezért már az elején a végleges szerkezetben gondolkodni: a három csomag ezért van előre létrehozva.

```
            ┌──────────────────────────────────────────────┐
  view      │  NÉZET (Swing): ablak, gombok, menü, Timer,   │
            │  párbeszédablakok                             │
            └──────────────┬───────────────▲───────────────┘
              parancsok,   │               │  értesítés (listener),
              kérés-DTO    │               │  DTO-k
            ┌──────────────▼───────────────┴───────────────┐
  model     │  MODELL (backend): a játék szabályai és       │
            │  állapota, győzelem, toplista; nincs Swing,   │
            │  nincs SQL                                    │
            └──────────────┬───────────────────────────────┘
                           │  mentés, lekérdezés (interfészen át)
            ┌──────────────▼───────────────────────────────┐
  persist-  │  PERZISZTENCIA: JDBC, SQL – az egyetlen hely, │
  ence      │  ahol SQL van                                 │
            └──────────────┬───────────────────────────────┘
                           ▼
                    adatbázis (SQLite-fájl vagy MySQL)
```

| Réteg | Csomag | Mi van benne | Mi **nincs** benne |
|---|---|---|---|
| Nézet | `game.view` | `JFrame`, gombok, menü, `javax.swing.Timer`, `JOptionPane`, `JDialog`; a felhasználó lépéseit továbbítja a modellnek, és a modell állapotát jeleníti meg | játékállapot, szabályok, SQL; a nézet nem dönti el, ki nyert |
| Modell (backend) | `game.model` | a játék szabályai és állapota, a győzelem felismerése, a toplista szabályai; a nézettel cserélt DTO-k; a tároló interfésze | `javax.swing`, `java.awt`, `java.sql` |
| Perzisztencia | `game.persistence` | a tároló megvalósítása: `CREATE TABLE IF NOT EXISTS`, `INSERT`, `SELECT` | játékszabály, felület |

**Szabályok, és miért:**

- **A modell nem használ Swinget.** Így a játék szabályai a felülettől függetlenek: ugyanaz a modell működne konzolos vagy webes felülettel is. Ez a Model-View lényege.
- **A modell értesíti a nézetet** (observer minta): a modell tárolja a feliratkozókat (pl. egy saját `GameListener` interfész listáját), és minden változáskor szól nekik; a nézet ekkor újrarajzol. A modell így nem ismeri a konkrét ablakot, csak az interfészt.
- **A nézet csak a modellt hívja, az adatbázist sosem.** A nézet egyetlen backend-objektumot kap (a játék modelljét), a mentést és a toplistát is attól kéri. Az eredményt a modell menti el, a saját állapotából (pl. a lépésszámot), így a felület nem menthet kitalált eredményt.
- **A határon DTO-k mennek át.** A DTO (*data transfer object*) egyszerű, változtathatatlan adatobjektum, Javában legegyszerűbben `record`. A nézet pl. egy `SaveScoreRequest(String name)`-et küld mentéskor, és `ScoreDto`-k listáját kapja a toplistához; a nézet így nem lát `Connection`-t, `ResultSet`-et és `SQLException`-t.
- **A tároló interfész mögött van.** A modell egy saját interfészt ismer (pl. `ScoreRepository`), a JDBC-s megvalósítás (pl. `JdbcScoreRepository`) a `persistence` csomagban van. A `SQLException`-t a tároló egy saját, nem ellenőrzött kivételbe csomagolja, így az SQL a perzisztencia rétegben marad.
- **A rétegeket a `main` köti össze**, pl.: `new GameWindow(new GameModel(new JdbcScoreRepository("game.db")))`. Ez az egyetlen hely, ahol a konkrét tároló kiválasztódik; SQLite és MySQL között itt (és a tároló osztályban) lehet váltani.

**Időmérés:** a `javax.swing.Timer`-t használd (nem a `java.util.Timer`-t): ez az eseménykezelő szálon (EDT) hívja meg a kódodat, így a felületet és a modellt nyugodtan módosíthatja. Swing-osztály, ezért a nézetbe kerül; másodpercenként meghívja a modell egy metódusát (pl. `tick()`), az időt pedig a modell számolja.

**Párbeszédablak a modell értesítéséből:** ha a modell egy saját metódusa közben értesít (pl. győzelemről), és a nézet erre modális ablakot nyit, majd új játékot indít, a modell a még be nem fejezett metódusa közben kapna új játékot. Ilyenkor a párbeszédet tedd `SwingUtilities.invokeLater(...)`-be: ez a mostani esemény feldolgozása utánra ütemezi.

---

## 6. Adatbázis: SQLite vagy MySQL

**Amelyiket választod, illetve amelyik a gépeden elérhető.** A kettő között csak a kapcsolódás és egy-két SQL-részlet más; a többi JDBC-hívás (`PreparedStatement`, `ResultSet` stb.) ugyanaz.

| | SQLite | MySQL |
|---|---|---|
| mi kell hozzá | semmi: a meghajtó benne van a `pom.xml`-ben | egy futó szerver (Docker-konténer, telepített MySQL vagy XAMPP) |
| hol vannak az adatok | egyetlen fájlban (pl. `game.db`), a projekt mappájában; ha nincs, az első kapcsolódáskor létrejön | a szerveren, a `progtech` adatbázisban |
| kapcsolódás | `DriverManager.getConnection("jdbc:sqlite:game.db")` | `DriverManager.getConnection("jdbc:mysql://localhost:3306/progtech", "progtech", "progtech")` |
| automatikus azonosító | `id INTEGER PRIMARY KEY AUTOINCREMENT` | `id INT AUTO_INCREMENT PRIMARY KEY` |
| szöveg | `TEXT` | `VARCHAR(30)` (a hosszt meg kell adni) |
| szöveg hossza egy `CHECK`-ben | `length(name)` | `CHAR_LENGTH(name)` (a `LENGTH` bájtot számol, az ékezetes betű 2 bájt) |
| időpont | `TIMESTAMP` | `DATETIME` |

**SQLite** a biztos választás: mindig működik, nincs mit elindítani. **MySQL** akkor jó, ha a gépen már fut egy szerver, és szeretnéd egy grafikus eszközzel (Workbench, phpMyAdmin) is látni a táblát.

### 6.1 Code first: a táblát a program hozza létre

A jó gyakorlat az, hogy a program maga hozza létre a tábláját, ha még nincs: `CREATE TABLE IF NOT EXISTS ...`. Így a program bármelyik üres adatbázison magától elindul, a tábla szerkezete a kóddal együtt változik, és nincs külön kézi lépés, amit el lehet felejteni. SQLite-nál ez az egyetlen út, MySQL-nél is ez az ajánlott.

**A tábla neve kezdődjön a program nevével** (pl. `game_scores`, nem csak `scores`): MySQL-ben egy adatbázisban (`progtech`) több program táblái is lehetnek (pl. a gyakorlatokéi), és egy általános nevű, de más oszlopú tábla ütközne.

### 6.2 Példa: egy tároló osztály JDBC-vel

Egy példa a `persistence` csomagba, SQLite-tal. Minden művelet saját kapcsolatot nyit, és a `try-with-resources` mindent bezár, hiba esetén is. A felhasználótól származó adat **csak `?` paraméterként** kerül az SQL-be, soha nem string-összefűzéssel: ez véd az *SQL injection* ellen.

```java
package game.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class JdbcScoreRepository {

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS game_scores (
                id        INTEGER   PRIMARY KEY AUTOINCREMENT,
                name      TEXT      NOT NULL,
                score     INTEGER   NOT NULL,
                played_at TIMESTAMP NOT NULL
            )""";

    private final String url;

    public JdbcScoreRepository(String dbFile) {
        this.url = "jdbc:sqlite:" + dbFile;
    }

    public void save(String name, int score) throws SQLException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO game_scores (name, score, played_at) VALUES (?, ?, ?)")) {
            statement.setString(1, name);
            statement.setInt(2, score);
            statement.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            statement.executeUpdate();
        }
    }

    public List<String> findTop(int limit) throws SQLException {
        List<String> result = new ArrayList<>();
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT name, score FROM game_scores ORDER BY score DESC, id LIMIT ?")) {
            statement.setInt(1, limit);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    result.add(rows.getString("name") + ": " + rows.getInt("score"));
                }
            }
        }
        return result;
    }

    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE);
        } catch (SQLException ex) {
            connection.close();
            throw ex;
        }
        return connection;
    }

}
```

A példa szándékosan egyszerű: a `findTop` itt szövegeket ad vissza, és a `SQLException` kifelé megy. A valódi megoldásban a tároló a modell saját típusával (pl. egy `Score` record) dolgozik, a `SQLException`-t egy saját kivételbe csomagolja, és a nézet DTO-kat kap a modelltől (ld. [5. fejezet](#5-javasolt-szerkezet-nézet-modell-perzisztencia)).

**MySQL-re** két dolog változik: a `connect()` URL-je, felhasználója és jelszava (ld. a fenti táblázatot), és a `CREATE TABLE` (`id INT AUTO_INCREMENT PRIMARY KEY`, `name VARCHAR(30) NOT NULL`, `played_at DATETIME NOT NULL`). A `save` és a `findTop` szóról szóra ugyanaz.

**Hasznos megszorítások:** `NOT NULL`, és `CHECK`, pl. `CHECK (score >= 0)`. Ha a Java oldali ellenőrzés elmaradna, az adatbázis akkor sem fogad el hibás sort.

### 6.3 MySQL-szerver előkészítése

Csak akkor kell, ha MySQL-t választasz. A program mindhárom esetben ugyanazzal a sorral kapcsolódik (`jdbc:mysql://localhost:3306/progtech`, felhasználó és jelszó: `progtech`). A szerver alapból a **3306**-os porton fut; egyszerre csak egy MySQL-szerver futhat rajta.

**a) Docker** (a gyakorlaton használt konténer). Egyetlen parancs (egy sorba írva):

    docker run --name progtech-mysql -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=progtech
        -e MYSQL_USER=progtech -e MYSQL_PASSWORD=progtech -p 3306:3306 -d mysql:latest

A konténer az első indításkor létrehozza a `progtech` adatbázist és felhasználót, a táblát pedig a programod (code first). Leállítás: `docker stop progtech-mysql`, újraindítás: `docker start progtech-mysql`; az adatok megmaradnak. Docker Desktopban a konténer zöld (*Running*) állapota mutatja, hogy fut.

**b) MySQL Workbench** (telepített MySQL-szerverrel; Windowson a *MySQL Installer* mindkettőt telepíti):

1. Fusson a szerver: Windowson a *Szolgáltatások* (Services) között a MySQL szolgáltatás (pl. `MySQL80`) *Running*, vagy a Workbenchben *Server ▸ Startup/Shutdown* ▸ *Start Server*.
2. A kezdőlapon a *Local instance …* csempe, belépés **root**-ként.
3. *File ▸ Open SQL Script…* ▸ a mellékelt `mysql-elokeszites.sql`, majd a villám ikon (*Execute*).

**c) XAMPP** (MySQL helyett MariaDB-t tartalmaz; a MySQL-meghajtó és a `jdbc:mysql://` URL ezzel is működik):

1. Az XAMPP Control Panelben a **MySQL** sorában *Start* (a sor zöld lesz). A phpMyAdminhoz az **Apache** sorában is *Start*.
2. A MySQL sorában *Admin*: megnyílik a phpMyAdmin (alapból a root jelszava üres).
3. Felül az *SQL* fül: másold be a `mysql-elokeszites.sql` tartalmát, majd *Indítás* (*Go*).

Apache nélkül is megy: a Control Panel *Shell* gombjával nyíló parancssorban `mysql -u root`, majd a szkript tartalmának bemásolása.

**Mit csinál a `mysql-elokeszites.sql`, és miért így?** Létrehozza a `progtech` adatbázist és a `progtech` felhasználót (jelszó: `progtech`), **táblát nem**: az a programod dolga (code first). A Docker-konténerhez nem kell, mert ott a konténer hozza létre ugyanezt a környezeti változókból. A szkript:

- **többször is lefuttatható** (`IF NOT EXISTS`), a meglévő adatokat nem törli;
- a felhasználót **négy címre** hozza létre (`localhost`, `127.0.0.1`, `::1`, `%`): az XAMPP-ban lehet egy névtelen felhasználó, amely a konkrét címeken megelőzné a `%`-ot, és a belépés hibás jelszóval meghiúsulna;
- a **legszűkebb jogosultság** elvét követi: csak `SELECT` (lekérdezés), `INSERT` (mentés) és `CREATE` (a tábla létrehozása; a `CREATE TABLE IF NOT EXISTS` akkor is ellenőrzi ezt a jogot, ha a tábla már létezik) jogot ad. Minden jog (`GRANT ALL`) nem kell, és kerülendő. Ha a programod mást is csinál (pl. töröl), csak azt az egy jogot add hozzá, mind a négy címre.

---

## 7. Figyelmeztetésmentes Swing-kód

A projekt üresen figyelmeztetés nélkül fordul. Hogy a saját kódod is így maradjon, érdemes tudni, honnan jön a leggyakoribb néhány figyelmeztetés.

**`extends JFrame` és társai.** A Swing-órákon gyakran így készül az ablak: `class GameWindow extends JFrame`. Ez **helyes**, de két figyelmeztetéssel jár:

| Figyelmeztetés | Hol | Miért | Mit tettünk |
|---|---|---|---|
| *serializable class has no definition of serialVersionUID* | `javac -Xlint`, VS Code, Eclipse | a Swing-komponensek `Serializable`-ök, de mi nem szerializáljuk őket | a `pom.xml` kikapcsolja (`-serial`) |
| *possible 'this' escape before subclass is fully initialized* | `javac -Xlint` (JDK 21-től) | a konstruktor kiadja a `this`-t (pl. `model.addListener(this)`), mielőtt egy esetleges leszármazott elkészülne | a `pom.xml` kikapcsolja (`-this-escape`) |
| *overridable method call in constructor* | NetBeans (sárga jelzés a sor elején) | a konstruktor felülírható metódust hív (`add`, `pack`, `setTitle` …) | – (csak az IDE jelzi, a fordítás tiszta) |

Mindegyik elkerülhető **kompozícióval**: az osztály nem örököl a `JFrame`-ből, hanem **van egy** `JFrame` mezője, és a konstruktorban azt állítja be:

```java
public final class GameWindow {

    private final JFrame frame = new JFrame("Game");

    public GameWindow() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(new JLabel("Hello"));
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    public void show() {
        frame.setVisible(true);
    }

}
```

Ugyanígy egy `JPanel` vagy `JDialog` mezővel. A `final` osztálynak nem lehet leszármazottja, így a konstruktorában kiadott `this` sem okozhat gondot. Mindkét változat elfogadott; a kompozícióval egyik IDE sem jelez semmit.

**Egyéb gyakori figyelmeztetések** (a `-Xlint:all` mutatja őket): nyers típus (`List` a `List<String>` helyett), hiányzó `@Override`, elavult (*deprecated*) metódus, ellenőrizetlen típuskényszerítés. Ezek jellemzően valódi hibára utalnak, érdemes kijavítani őket.

**macOS-en nem látszik a gombok háttérszíne?** A macOS saját kinézete (*Aqua*) nem rajzolja ki a `setBackground`-dal beállított gombszínt. A Swing saját, minden rendszeren egyforma kinézete (*Metal*) igen; a `main` elején, az ablak létrehozása előtt állítsd be:

```java
try {
    UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
} catch (ReflectiveOperationException | UnsupportedLookAndFeelException ex) {
    System.err.println("Could not set the look and feel: " + ex.getMessage());
}
```

---

## 8. Átnevezés

**Nem kell átnevezni semmit**: a `game` csomag és a `Game` osztály általános név, így is maradhat. Ha mégis a játék nevére szeretnéd átnevezni a főosztályt vagy a csomagot, a főosztály neve **négy helyen** szerepel, mindegyikben át kell írni:

| Fájl | Mit |
|---|---|
| `pom.xml` | `<exec.mainClass>game.Game</exec.mainClass>` |
| `nbactions.xml` | `<exec.mainClass>game.Game</exec.mainClass>` (háromszor) |
| `.run/Game.run.xml` | `MAIN_CLASS_NAME` |
| `.vscode/launch.json` | `"mainClass"` |

Az átnevezést az IDE refaktorálása végezze (NetBeans: *Refactor ▸ Rename*, IntelliJ: *Shift+F6*, VS Code: *F2*), mert az a hivatkozásokat is átírja; a fenti négy fájlt viszont kézzel kell javítani. Az `artifactId`-t (`game`) nem érdemes átírni: az IntelliJ (`<module name="game"/>`) és a VS Code (`"projectName": "game"`) beállítása erre hivatkozik.

---

## 9. Internet nélkül: a JDBC-meghajtók jarjaival

**Mikor kell ez?** A Maven az első fordításkor letölti a saját pluginjait és a két meghajtót a gép gyorsítótárába (a felhasználói mappában a `.m2` mappába); ehhez internet kell. Utána már onnan dolgozik, internet nélkül is. Ha tehát a gépen egyszer, internettel már lefutott a projekt, ez a fejezet nem kell. Ha viszont **nincs internet, és a gyorsítótár üres**, a Maven nem tud fordítani (*Could not resolve …*, *Could not transfer artifact …*, *Unknown host repo.maven.apache.org* és hasonló hibák). Ekkor ugyanezt a projektet Maven nélkül, a `jdbc-meghajtok` mappa jarjaival lehet használni; a kódon semmit nem kell változtatni.

**Miért megy Maven nélkül is?** A program kódja csak a JDK-t használja: a JDBC (`java.sql`) a JDK része, a Swing is. A meghajtó jarja **csak futáskor** kell, a classpathon: a `DriverManager` onnan találja meg a meghajtót az URL alapján (`jdbc:sqlite:…`, `jdbc:mysql:…`). Fordításhoz nem kell semmi a JDK-n kívül.

| Jar | Mire |
|---|---|
| `sqlite-jdbc-3.55.0.0.jar` | SQLite; egyetlen jar, nincs további függősége |
| `mysql-connector-j-26.10.0.jar` | MySQL (és az XAMPP MariaDB-je); a JDBC-hez önmagában elég |

Csak azt a jart kell hozzáadni, amelyik adatbázist használod. A verziók ugyanazok, mint a `pom.xml`-ben.

### 9.1 NetBeans

Internet nélkül a Maven-projekt nem fordul, ezért ugyanazokból a forrásokból egy Ant-projektet készítünk:

1. *File ▸ New Project… ▸ Java with Ant ▸ Java Project with Existing Sources* ▸ *Next*.
2. *Project Name*: pl. `game-ant`; *Project Folder*: egy **új, üres** mappa (ne a `ZH-kiindulo`) ▸ *Next*.
3. *Source Package Folders* ▸ *Add Folder…* ▸ a `ZH-kiindulo/src/main/java` mappa ▸ *Finish*. A forrásfájlok a helyükön maradnak, a NetBeans azokat szerkeszti.
4. A projektben a *Libraries* mappán jobb klikk ▸ *Add JAR/Folder…* ▸ a `jdbc-meghajtok` mappából a használt jar.
5. A projekten jobb klikk ▸ *Properties ▸ Run*: *Main Class*: `game.Game`, *VM Options*: `--enable-native-access=ALL-UNNAMED`.
6. *Run* (F6).

### 9.2 IntelliJ IDEA

Az IntelliJ a projektet internet nélkül is megnyitja (*File ▸ Open* → a `ZH-kiindulo` mappa), és a saját fordítójával fordít; a Maven-ablakban ilyenkor hibát jelez (a pluginokat és a meghajtókat nem tudja feloldani), de a programot ez nem akadályozza. Csak a meghajtót kell kézzel hozzáadni:

1. *File ▸ Project Structure ▸ Modules* ▸ a `game` modul ▸ *Dependencies* fül ▸ *+* ▸ *JARs or Directories…* ▸ a `jdbc-meghajtok` mappából a használt jar ▸ *OK*.
2. A **Game** futtatási konfigurációval *Run* (Shift+F10); az `--enable-native-access` kapcsoló abban már be van állítva.

Ha később a Maven-projektet újratölti (*Reload*), a kézzel hozzáadott jar kikerül: ekkor az 1. lépést meg kell ismételni.

### 9.3 VS Code

Internet nélkül a VS Code Maven-támogatása nem tudja feloldani a függőségeket, és a projektet nem fordítja. Ilyenkor kapcsold ki a Maven-importot, és add meg a forrásmappát és a jarokat; a `.vscode/settings.json` tartalma legyen ez:

```json
{
    "java.import.maven.enabled": false,
    "java.project.sourcePaths": ["src/main/java"],
    "java.project.referencedLibraries": ["jdbc-meghajtok/*.jar"],
    "java.debug.settings.vmArgs": "--enable-native-access=ALL-UNNAMED"
}
```

Utána a *Command Palette*-ből (Ctrl+Shift+P) *Java: Clean Java Language Server Workspace* ▸ *Reload and delete*. A `.vscode/launch.json`-ból töröld a `"projectName": "game",` sort (Maven nélkül a projekt neve a mappa neve), majd *Run ▸ Run Without Debugging* (Ctrl+F5).

### 9.4 Parancssor

Ebből a mappából (Windowson `;`, macOS-en és Linuxon `:` a classpath elválasztója):

```bash
javac -d out src/main/java/game/*.java src/main/java/game/*/*.java
java --enable-native-access=ALL-UNNAMED -cp "out;jdbc-meghajtok/sqlite-jdbc-3.55.0.0.jar" game.Game
```

### 9.5 Saját projektben

A jarok egy teljesen saját projektben is használhatók (pl. ha nem ebből a kiinduló projektből indulsz): ugyanúgy, mint fent, a használt jart a projekt könyvtárai közé kell tenni (NetBeans: *Libraries ▸ Add JAR/Folder…*, IntelliJ: *Project Structure ▸ Modules ▸ Dependencies*), és SQLite-nál a futtatáshoz megadni az `--enable-native-access=ALL-UNNAMED` kapcsolót.

---

## 10. Hibaelhárítás

| Jelenség | Ok | Megoldás |
|---|---|---|
| *A projekthez JDK 21 vagy újabb kell.* | az IDE régebbi JDK-val fordít | NetBeans: jobb klikk a projekten ▸ *Properties ▸ Build ▸ Compile ▸ Java Platform*; IntelliJ: *File ▸ Project Structure ▸ Project ▸ SDK*; VS Code: a `JAVA_HOME` vagy a *Java: Configure Java Runtime* parancs |
| IntelliJ-ben nincs **Game** konfiguráció | a projekt nem Maven-projektként nyílt meg (pl. a fölötte lévő mappát nyitottad meg) | *File ▸ Open* → pontosan ez a mappa (ahol a `pom.xml` van) |
| VS Code-ban piros minden import | a Java-bővítmény még tölt, vagy nincs telepítve | várd meg, amíg a jobb alsó sarokban a *Java: Ready* megjelenik; ha nincs bővítmény, telepítsd az *Extension Pack for Java*-t |
| *Could not resolve dependencies* / *Could not transfer artifact* | a Maven nem tudja letölteni a függőségeket (nincs internet) | ha a gépen van internet, *Reload* / *Build* újra; ha nincs, saját projekt a `jdbc-meghajtok` jarjaival (ld. [9. fejezet](#9-internet-nélkül-a-jdbc-meghajtók-jarjaival)) |
| *No suitable driver found for jdbc:…* | elírt URL (pl. `jdbc:sqllite:`, `jdbc:mysql:/`), vagy saját projektben a jar nincs a classpathon | az URL pontosan: `jdbc:sqlite:game.db`, illetve `jdbc:mysql://localhost:3306/progtech`; saját projektben add hozzá a jart |
| *Communications link failure* | a MySQL-szerver nem fut, vagy nem a 3306-os porton | indítsd el (Docker Desktop, Workbench, XAMPP), és nézd meg a portot |
| *Access denied for user 'progtech'* | rossz jelszó, vagy a felhasználó nincs létrehozva | Docker: a konténer környezeti változói; Workbench / XAMPP: futtasd le a `mysql-elokeszites.sql`-t |
| *CREATE command denied* / *INSERT command denied* | a felhasználónak nincs joga | a szkript `GRANT` sorait ellenőrizd |
| *[SQLITE_ERROR] SQL error or missing database (no such table …)* | a tábla nem jött létre | a `CREATE TABLE IF NOT EXISTS` fusson le minden kapcsolódáskor, a lekérdezés előtt |
| nem látszik a `game.db` | más a munkakönyvtár | a három IDE-beállítás és az `mvn exec:java` a projekt mappáját használja; `java -jar`-ral az aktuális könyvtár a munkakönyvtár |
| *WARNING: A restricted method in java.lang.System has been called* | hiányzik az `--enable-native-access` kapcsoló | a projekt beállításaival indítsd (ld. [4. fejezet](#4-az-ide-beállítások-és-miért-vannak-benne)), ne egy saját, kézzel létrehozott konfigurációval |
| a gombok háttérszíne macOS-en nem látszik | a macOS saját kinézete | a cross-platform kinézet (ld. [7. fejezet](#7-figyelmeztetésmentes-swing-kód)) |
