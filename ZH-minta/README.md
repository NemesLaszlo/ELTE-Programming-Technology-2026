# Elárasztás – minta-ZH mintamegoldással

Ez a mappa egy **minta félév végi géptermi ZH** a feladatlappal és a mintamegoldással. A felépítése, a szintjei és a terjedelme olyan, mint az igazi ZH-é, így gyakorlásra is használható: először próbáld meg magad megoldani a feladatlap alapján, és csak utána nézd meg a megoldást.

| Mi | Hol |
|---|---|
| a feladatlap | [`FELADAT.md`](FELADAT.md), [`FELADAT.pdf`](FELADAT.pdf) |
| a teljes (jeles) megoldás | [`Flood/`](Flood/) |
| az elégséges, a közepes és a jó szint állapota külön-külön | [`Szintek/`](Szintek/), leírás: [`Szintek/README.md`](Szintek/README.md) |
| MySQL-szerver előkészítése (Workbench, XAMPP) | [`mysql-elokeszites.sql`](mysql-elokeszites.sql) |
| ez a leírás, és a diagramok külön is | `README.md`, `README.pdf`, [`uml/`](uml/) |

A ZH-hoz kiinduló projektként a repó [`ZH-kiindulo`](../ZH-kiindulo/) mappája használható. **A ZH-n tesztet nem kell írni**, ezért a mintamegoldás sem tartalmaz teszteket: csak azt, amit a feladat kér.

**Projekt:** `flood` (Maven, JDK 21 vagy újabb, Swing, SQLite)

**Funkciók (jeles szint):**

- 6 × 6, 10 × 10 és 14 × 14 méretű tábla, hat színnel; az ablak mérete igazodik a táblához
- egy kattintás: az elárasztott terület a kattintott mező színét kapja, és elnyeli az ilyen színű szomszédait
- lépésszámláló a lépéskorláttal (15 / 25 / 35), óra (`javax.swing.Timer`), az elárasztott mezők száma az állapotsorban
- festékcsepp: 15 másodpercenként a gép egy területen kívüli mezőt átfest
- győzelem után névbekérés, mentés SQLite-ba, toplista, majd automatikusan új játék; vereség után új játék
- toplista méretenként: a 10 legjobb eredmény (kevesebb lépés, azon belül rövidebb idő)
- háromrétegű felépítés: nézet, modell (backend), perzisztencia; a nézet egyetlen backend-objektumot (`GameModel`) hív, és vele csak DTO-kon keresztül cserél adatot, az adatbázist sosem éri el közvetlenül

![A játék ablaka](uml/window.png)

---

## 1. A játék elemzése

### 1.1 Szabályok

- A tábla n × n mező, n ∈ {6, 10, 14}. Minden mező hat szín (0–5) valamelyike, kezdetben véletlenszerűen.
- **Elárasztott terület:** a (0, 0)-ból oldalszomszédokon át elérhető, vele azonos színű mezők.
- **Lépés** (r, c)-re kattintva: a terület minden mezője az (r, c) mező színét kapja. Ha ez a szín már a terület színe, nem történik semmi, és ez **nem lépés**.
- **Győzelem:** a tábla egyszínű (a terület az egész tábla). Ekkor vége a játéknak, több lépést nem fogadunk el.
- **Vereség:** elfogyott a lépéskorlát (6 × 6: 15, 10 × 10: 25, 14 × 14: 35), és a tábla nem egyszínű. Az utolsó megengedett lépéssel még lehet nyerni: a győzelmet vizsgáljuk előbb.
- **Festékcsepp:** minden 15. másodpercben a gép egy véletlen, a területen **kívüli** mezőt átfest egy másik véletlen színre. Nem számít lépésnek. Ha épp ettől lesz egyszínű a tábla, az is győzelem.
- **Pontszám:** a lépésszám, **kevesebb a jobb**; egyenlő lépésszámnál a rövidebb idő a jobb.

### 1.2 Az elárasztott terület kiszámítása

A területet **nem tároljuk**, hanem minden alkalommal kiszámoljuk egy szélességi bejárással (BFS) a (0, 0)-ból: egy sorba (`ArrayDeque`) tesszük a mezőket, a már bejártakat egy `boolean[][]` tömbben jelöljük, és csak a táblán belüli, azonos színű oldalszomszédokra lépünk tovább (`Board.region`). Ennek két előnye van:

1. **Nem romolhat el:** nincs külön nyilvántartás, amit minden színezésnél, festékcseppnél, új játéknál karban kellene tartani.
2. **Az elnyelés magától megtörténik:** az átszínezés után a következő bejárás már a szomszédos, azonos színű mezőkkel együtt adja a területet.

Egy bejárás legfeljebb 14 · 14 = 196 mezőt néz meg, ez kattintásonként és másodpercenként is elhanyagolható.

### 1.3 A kezdőállás és a lépéskorlát

A kezdőállás véletlen színezés. Ha véletlenül egyszínű lenne (ez már nyert állás volna), a jobb alsó mezőt átszínezzük (`Board.random`); újrasorsolás helyett így nincs ciklus. A lépéskorlátok úgy vannak megválasztva, hogy egy egyszerű, mohó stratégia (mindig a területet leginkább növelő szín) a festékcseppekkel együtt is szinte mindig beleférjen, de figyelmetlen játékkal el lehessen fogyni.

### 1.4 A festékcsepp

A csepp csak a területen **kívüli** mezőt festheti át: ha a terület egy mezőjét festené, a játékos már elvégzett munkáját rontaná el. A kívüli mezők közül egyenletesen sorsolunk (a k-adik kívüli mezőt keressük meg, k véletlen), és az új szín a régitől biztosan különbözik (öt lehetőség közül sorsolunk, és a régi színtől kezdve eggyel feljebb toljuk).

### 1.5 Felhasználói felület

```
┌─ Flood ───────────────────────────────────────────────────┐
│ Game                                                      │  Game ▸ New game ▸ 6x6 / 10x10 / 14x14
├───────────────────────────────────────────────────────────┤       High scores
│ ▓▓ ░░ ▒▒ ▒▒ ██ ...                                        │       ───────────
│ ░░ ░░ ▓▓ ▒▒ ██ ...                                        │       Exit
│ ...                                                       │
├───────────────────────────────────────────────────────────┤
│ Size: 10x10   Steps: 7/25   Time: 01:15   Flooded: 34/100 │
│ Paint drop: row 3, column 8                               │  (piros, csak ha volt)
└───────────────────────────────────────────────────────────┘
```

- **Győzelem:** `JOptionPane.showInputDialog` gratulál (lépés, idő), és bekéri a nevet. Érvénytelen névnél (lásd [5.1](#51-védelmek)) figyelmeztet, és újra kérdez. Cancel esetén nem ment. Mentés után megnyílik a toplista, bezárása után új játék indul ugyanazzal a mérettel.
- **Vereség:** üzenet (`Out of moves!`), utána új játék ugyanazzal a mérettel.
- **Toplista:** modális ablak, fent méretválasztó `JComboBox`, középen `JTable` (#, Name, Steps, Time, Date). Amíg nyitva van, **az óra áll**.
- A felület és a hibaüzenetek szövegei angolok és ékezet nélküliek, így minden rendszeren és az IDE-k konzolján is ugyanúgy jelennek meg.
- A program a Swing saját, minden rendszeren egyforma kinézetét (Metal) használja: a macOS saját kinézete a gombok háttérszínét nem rajzolná ki, a tábla fehér maradna.

---

## 2. Architektúra

Háromrétegű felépítés: nézet (frontend) → modell (backend) → perzisztencia. A függőségek **csak lefelé** mutatnak: a modell semmit nem tud a felületről, és SQL-t sem tartalmaz.

**A backend egy egység, egyetlen belépési ponttal: a `GameModel`-lel.** A nézet csak ezt az egy objektumot kapja és hívja, a játékhoz és a toplistához is. A toplista szabályai (`Leaderboard`), a tárolás (`ScoreRepository`, `JdbcScoreRepository`) és a tábla (`Board`) a backend belső ügye, a nézet nem is látja őket (a `Board` és a `Leaderboard` csomagszintű). **Az adatbázis a backend része: a nézet sosem hívja közvetlenül**, az eredményt is a `GameModel` menti. Ha a Swing felületet lecseréljük (konzolra, webre, JavaFX-re), a játék szabályai és a toplista mentése együtt, változatlanul megy tovább.

**A határon csak DTO-k mennek át**, mint egy valódi alkalmazásban a frontend és a szerver között:

| Irány | Mi megy át | Példa |
|---|---|---|
| nézet → backend | **parancsok** egyszerű értékekkel | `select(row, col)`, `tick()`, `newGame(size)` |
| nézet → backend | **kérés-DTO** | `saveScore(new SaveScoreRequest(name))` |
| backend → nézet | a játék állapota **pillanatkép-DTO-ként** | `getState()` → `GameStateDto` |
| backend → nézet | a toplista **DTO-kként** | `topScores(size)` → `List<ScoreDto>` |
| backend → nézet | értesítések egyszerű értékekkel (observer) | `gameChanged()`, `gameWon(steps, s)`, `gameLost(steps, s)`, `paintDropped(r, c)` |

```mermaid
flowchart TB
    subgraph view["view – NÉZET (Swing): csak a GameModel-t hívja, csak DTO-t lát"]
        GW[GameWindow]
        BV[BoardView]
        SD[ScoreDialog]
    end
    subgraph model["model – MODELL és BACKEND (nincs Swing, nincs SQL)"]
        GM["GameModel<br/>a backend egyetlen belépési pontja"]
        DTO["DTO-k<br/>GameStateDto, ScoreDto ↑<br/>SaveScoreRequest ↓"]
        B[Board]
        BS[BoardSize]
        GL[/"GameListener<br/>interfész"/]
        LB["Leaderboard<br/>save, top → ScoreDto<br/>modell: Score"]
        SR[/"ScoreRepository<br/>interfész"/]
    end
    subgraph persistence["persistence – PERZISZTENCIA (JDBC, SQL)"]
        JSR["JdbcScoreRepository<br/>CREATE TABLE, INSERT, SELECT"]
    end
    DB[(flood.db<br/>SQLite)]

    GW -->|"tick, newGame,<br/>saveScore(SaveScoreRequest)"| GM
    BV -->|"select,<br/>getState() → GameStateDto"| GM
    SD -->|"topScores(size)<br/>→ List&lt;ScoreDto&gt;"| GM
    GM -. értesít .-> GL
    GW -. megvalósítja .-> GL
    GM -->|"save, top"| LB
    GM --> B
    LB -->|"save(Score), findTop(n, 10)"| SR
    JSR -. megvalósítja .-> SR
    JSR -->|JDBC| DB
```

| Réteg | Csomag | Feladat | Mit **nem** csinál |
|---|---|---|---|
| Nézet (frontend) | `flood.view` | ablak, menü, gombok, Timer, párbeszédablakok; csak a `GameModel`-t hívja, a kapott DTO-kat (`GameStateDto`, `ScoreDto`) jeleníti meg, mentéskor `SaveScoreRequest`-et küld | nem tárol játékállapotot, nem dönti el, ki nyert; a `Board`-ot, a `Score`-t, a `Leaderboard`-ot, a tárolót, a `persistence` csomagot és a `java.sql`-t nem ismeri |
| Modell (backend) | `flood.model` | a backend belépési pontja (`GameModel`): a játék szabályai, állapota, lépés, lépéskorlát, idő, győzelem, vereség, festékcsepp, az eredmény mentése és a toplista; a határon átmenő DTO-k; belül: a tábla (`Board`), a toplista szabályai (`Leaderboard`), a tárolt sor modellje (`Score`), a tárolás elvárt felülete (`ScoreRepository`) és hibája (`StorageException`) | nem rajzol, nem időzít magától; nincs benne `javax.swing`, `java.awt`, `java.sql` |
| Perzisztencia | `flood.persistence` | a `ScoreRepository` megvalósítása (`JdbcScoreRepository`): tábla létrehozása, mentés, a legjobbak lekérdezése méretenként; **az egyetlen osztály, amiben SQL van** | nem tud a játékról és a felületről; a nézet nem hívja |

A rétegeket a `main` (`Flood`) köti össze: `new GameWindow(new GameModel(new JdbcScoreRepository("flood.db")))`. Ez az egyetlen hely, ahol a konkrét tároló kiválasztódik (az iparban ezt *composition root*-nak hívják; nagyobb programban egy DI-keretrendszer, pl. a Spring végzi). MySQL-re váltáskor csak a tároló osztály és ez a sor változik.

**Hol van a Timer, és miért ott?** A `javax.swing.Timer` Swing-osztály, ezért a nézetben van. Másodpercenként meghívja a `model.tick()`-et. A modell **számolja** az időt és **dönti el**, mikor hullik festékcsepp. A Swing-féle Timer az eseménykezelő szálon (EDT) fut, így a modellt és a felületet nyugodtan módosíthatja (a `java.util.Timer` külön szálon futna).

**Miért nem hívja a nézet az adatbázist?** Mert az adatbázis a backend belső ügye. Győzelemkor a nézet csak a nevet küldi (`model.saveScore(new SaveScoreRequest(name))`); a táblaméretet, a lépésszámot és az időt a `GameModel` a saját, megnyert játékából veszi, így a felület nem menthet „kitalált” eredményt. Egy játék eredménye csak egyszer menthető, és csak ha a játékos nyert (különben `IllegalStateException`). Az ellenőrzés sorrendje olyan, mint egy szerveres API-nál: előbb a kérés tartalma (hiányzó kérés, érvénytelen név: `IllegalArgumentException`, mint a HTTP 400), csak utána a játék állapota (`IllegalStateException`, mint a 409).

**Miért pillanatkép a játék állapota?** A nézet nem a modell gettereit hívja egyenként, és nem kapja meg a `Board`-ot sem: a `getState()` egy `GameStateDto`-t ad, amely a tábla színeit és az állapotsor adatait egyben tartalmazza. A DTO **megváltoztathatatlan** (immutable): a színek listája mély másolat (`List.copyOf`), így a nézet akkor sem tudná a játék állását módosítani, ha akarná. A játékot csak a parancsok (`select`, `tick`, `newGame`) léptetik.

**Modell és DTO.** A `Score` a **modell**: a tábla egy sora (`name`, `boardSize`, `steps`, `seconds`, `playedAt`), ezzel dolgozik a backend és a tároló. A `ScoreDto` a **DTO**: amit a nézet kap (`rank`, `name`, `steps`, `seconds`, `playedAt`). A helyezést a tábla nem tárolja, a backend számolja (`Leaderboard.toDto`). A táblaméret nincs benne, mert a lista eleve egy méretre szól.

**Miért interfész a tároló?** A `Leaderboard` a `ScoreRepository` interfészt ismeri, nem a JDBC-s osztályt; a konkrét tárolót a `GameModel` konstruktora kapja. A `SQLException`-t a tároló `StorageException`-né csomagolja (ez a `model` csomagban van), így a nézet nem függ a `java.sql`-től. Ha az adatbázis nem érhető el, a mentés és a toplista hibaüzenetet ad, a játék ugyanúgy megy tovább.

**Miért nem öröklődnek a nézet osztályai a Swing-osztályokból?** A `GameWindow` egy `JFrame`-et, a `BoardView` egy `JPanel`-t, a `ScoreDialog` egy `JDialog`-ot **használ** (kompozíció), nem örököl belőlük. Az `extends JFrame` is helyes megoldás, de két figyelmeztetéssel jár: a NetBeans jelzi, hogy a konstruktor felülírható metódust hív (`add`, `pack` …), a VS Code (és az Eclipse) pedig, hogy a szerializálható osztályból hiányzik a `serialVersionUID`. Kompozícióval egyik sem jön elő, és a `pom.xml` a teljes `-Xlint:all` mellett is figyelmeztetésmentesen fordul. A konstruktorban feliratkozó vagy saját metódust hívó osztályok `final`-ok, ezért a javac `this-escape` figyelmeztetése sem jön elő.

### Fájlok

```
ZH-minta/
├── FELADAT.md, FELADAT.pdf         a minta-ZH feladatlapja
├── README.md, README.pdf           ez a leírás
├── mysql-elokeszites.sql           MySQL Docker nélkül (Workbench, XAMPP): adatbázis, felhasználó, tábla
├── uml/                            a diagramok külön is (.mmd forrás, .svg, .png) és az ablak képe
├── Szintek/                        az elégséges, a közepes és a jó szint állapota (ld. Szintek/README.md)
│   ├── 2-elegseges/
│   ├── 3-kozepes/
│   └── 4-jo/
└── Flood/                          a teljes (jeles) megoldás
    ├── pom.xml                     Maven: sqlite-jdbc, futtatható jar, JDK 21+ ellenőrzés
    ├── nbactions.xml               NetBeans Run (F6) beállítás
    ├── .run/Flood.run.xml          IntelliJ IDEA futtatási beállítás
    ├── .vscode/                    VS Code futtatási beállítás (launch.json, settings.json, extensions.json)
    ├── .mvn/jvm.config             natív hozzáférés az "mvn exec:java"-hoz
    ├── .gitattributes, .gitignore  LF sorvégek minden rendszeren; a build- és IDE-fájlok kizárása
    └── src/main/java/flood/
        ├── Flood.java              main: a rétegek létrehozása és összekötése (composition root)
        ├── model/                  MODELL (backend)
        │   ├── BoardSize.java      enum: 6x6, 10x10, 14x14 a lépéskorláttal
        │   ├── Board.java          a tábla: színek, terület (BFS), elárasztás (csomagszintű)
        │   ├── GameListener.java   a modell értesítései (observer)
        │   ├── GameModel.java      a backend belépési pontja: lépés, idő, győzelem, vereség, festékcsepp, mentés, toplista
        │   ├── GameStateDto.java   record, DTO: a játék állapota pillanatképként
        │   ├── Leaderboard.java    a toplista szabályai (csomagszintű): név-ellenőrzés, mentés időponttal, top 10 DTO-ként
        │   ├── SaveScoreRequest.java  record, kérés-DTO: a nézettől érkező név
        │   ├── Score.java          record, a modell: a tábla egy sora
        │   ├── ScoreDto.java       record, a DTO: helyezés, név, lépés, idő, dátum
        │   ├── ScoreRepository.java  interfész: amit a backend a tárolótól vár
        │   └── StorageException.java  a tárolás hibája (a SQLException helyett)
        ├── persistence/            PERZISZTENCIA
        │   └── JdbcScoreRepository.java  SQLite: CREATE, INSERT, SELECT a legjobbak méretenként
        └── view/                   NÉZET
            ├── GameWindow.java     főablak, menü, állapotsor, Timer, győzelem és vereség kezelése
            ├── BoardView.java      a gombrács és a hat szín
            └── ScoreDialog.java    toplista-ablak (JTable, méretválasztó)
```

---

## 3. UML osztálydiagramok

Az osztálydiagram három részben: egy diagramon az összes osztály A4-es oldalon olvashatatlanul kicsi lenne. A részek között a közös osztályok (pl. a `GameModel`) tagok nélkül, hivatkozásként jelennek meg.

### 3.1 A játék: modell, tábla, értesítések, DTO-k

```mermaid
classDiagram
    direction TB

    class BoardSize {
        <<enumeration>>
        SMALL
        MEDIUM
        LARGE
        -n : int
        -moveLimit : int
        +getN() int
        +getMoveLimit() int
        +toString() String
    }

    class Board {
        ~COLOR_COUNT : int = 6$
        -DIRECTIONS : int[][]$
        -size : int
        -colors : int[][]
        -Board(colors : int[][])
        ~random(size : int, random : Random) Board$
        ~getSize() int
        ~colorAt(row : int, col : int) int
        ~region() boolean[][]
        ~regionSize() int
        ~flood(color : int) boolean
        ~paint(row : int, col : int, color : int)
        ~isUniform() boolean
        -isInside(row : int, col : int) boolean
        -checkInside(row : int, col : int)
        -checkColor(color : int)$
    }

    class GameListener {
        <<interface>>
        +gameChanged()
        +gameWon(steps : int, seconds : int)
        +gameLost(steps : int, seconds : int)
        +paintDropped(row : int, col : int)
    }

    class GameModel {
        +COLOR_COUNT : int = 6$
        +DROP_PERIOD : int = 15$
        +MAX_NAME_LENGTH : int = 30$
        -random : Random
        -leaderboard : Leaderboard
        -listeners : List~GameListener~
        -board : Board
        -boardSize : BoardSize
        -steps : int
        -elapsedSeconds : int
        -over : boolean
        -won : boolean
        -scoreSaved : boolean
        +GameModel(repository : ScoreRepository)
        +addListener(listener : GameListener)
        +newGame(size : BoardSize)
        +select(row : int, col : int)
        +tick()
        +getState() GameStateDto
        +saveScore(request : SaveScoreRequest)
        +topScores(size : BoardSize) List~ScoreDto~
        +isValidName(name : String) boolean$
        -start(size : BoardSize, fresh : Board)
        -dropPaint()
        -checkEnd()
        -fireGameChanged()
    }

    class GameStateDto {
        <<record>>
        boardSize : BoardSize
        colors : List~List~Integer~~
        steps : int
        elapsedSeconds : int
        flooded : int
        over : boolean
        +size() int
        +colorAt(row : int, col : int) int
        +moveLimit() int
    }

    class SaveScoreRequest {
        <<record>>
        name : String
    }

    class Leaderboard {
        <<toplista, ld. lent>>
    }
    class ScoreRepository {
        <<interface>>
    }

    GameModel "1" *-- "1" Board : board
    GameModel --> BoardSize : boardSize
    GameModel o-- "*" GameListener : listeners
    GameModel "1" *-- "1" Leaderboard : leaderboard
    GameModel ..> GameStateDto : létrehozza
    GameModel ..> SaveScoreRequest : fogadja
    GameModel ..> ScoreRepository : a konstruktorban kapja
```

### 3.2 A toplista és a tárolás: backend és perzisztencia

```mermaid
classDiagram
    direction TB

    namespace model {
        class Leaderboard {
            ~TOP_LIMIT : int = 10$
            ~MAX_NAME_LENGTH : int = 30$
            -NAME_PATTERN : Pattern$
            -repository : ScoreRepository
            ~Leaderboard(repository : ScoreRepository)
            ~save(name : String, size : BoardSize, steps : int, seconds : int)
            ~top(size : BoardSize) List~ScoreDto~
            ~toDto(rank : int, score : Score) ScoreDto$
            ~isValidName(name : String) boolean$
        }
        class Score {
            <<record>>
            name : String
            boardSize : int
            steps : int
            seconds : int
            playedAt : LocalDateTime
        }
        class ScoreDto {
            <<record>>
            rank : int
            name : String
            steps : int
            seconds : int
            playedAt : LocalDateTime
        }
        class ScoreRepository {
            <<interface>>
            +save(score : Score)
            +findTop(boardSize : int, limit : int) List~Score~
        }
        class StorageException {
            +StorageException(message : String, cause : Throwable)
        }
    }

    namespace persistence {
        class JdbcScoreRepository {
            -CREATE_TABLE : String$
            -INSERT_SCORE : String$
            -SELECT_TOP : String$
            -url : String
            -tableChecked : boolean
            +JdbcScoreRepository(dbFile : String)
            +save(score : Score)
            +findTop(boardSize : int, limit : int) List~Score~
            -connect() Connection
        }
    }

    class GameModel {
        <<ld. fent>>
    }

    GameModel "1" *-- "1" Leaderboard : leaderboard
    Leaderboard --> ScoreRepository : repository
    Leaderboard ..> Score : létrehozza
    Leaderboard ..> ScoreDto : létrehozza
    JdbcScoreRepository ..|> ScoreRepository
    JdbcScoreRepository ..> Score : menti / létrehozza
    JdbcScoreRepository ..> StorageException : dobja
    StorageException --|> Exception
```

### 3.3 A nézet és a main

```mermaid
classDiagram
    direction TB

    namespace view {
        class GameWindow {
            -model : GameModel
            -frame : JFrame
            -boardView : BoardView
            -statusLabel : JLabel
            -messageLabel : JLabel
            -timer : Timer
            +GameWindow(model : GameModel)
            +show()
            +gameChanged()
            +gameWon(steps : int, seconds : int)
            +gameLost(steps : int, seconds : int)
            +paintDropped(row : int, col : int)
            -handleWin(steps : int, seconds : int)
            -handleLoss(steps : int, seconds : int)
            -askName(message : String) String
            -saveScore(name : String)
            -startNewGame(size : BoardSize)
            -showScores()
            -createMenuBar() JMenuBar
            -showDatabaseError(ex : StorageException)
            ~formatTime(seconds : int) String$
        }
        class BoardView {
            ~COLORS : Color[]$
            -GRID : Color$
            -CELL_SIZE : int = 40$
            -model : GameModel
            -panel : JPanel
            -buttons : JButton[][]
            +BoardView(model : GameModel)
            +getComponent() JComponent
            +rebuild()
            +refresh()
            -createButton(row : int, col : int) JButton
        }
        class ScoreDialog {
            -COLUMNS : String[]$
            -model : GameModel
            -dialog : JDialog
            -tableModel : DefaultTableModel
            +ScoreDialog(owner : JFrame, model : GameModel, initialSize : BoardSize)
            +show()
            -load(size : BoardSize)
        }
    }

    class Flood {
        -DB_FILE : String$
        +main(args : String[])$
        -useCrossPlatformLookAndFeel()$
    }

    class GameModel {
        <<backend>>
    }
    class GameListener {
        <<interface>>
    }
    class GameStateDto {
        <<record>>
    }
    class ScoreDto {
        <<record>>
    }
    class SaveScoreRequest {
        <<record>>
    }
    class JdbcScoreRepository

    GameWindow ..|> GameListener
    GameWindow --> GameModel
    GameWindow "1" *-- "1" BoardView
    GameWindow ..> ScoreDialog : létrehozza
    GameWindow ..> SaveScoreRequest : létrehozza
    BoardView --> GameModel
    BoardView ..> GameStateDto : megjeleníti
    ScoreDialog --> GameModel
    ScoreDialog ..> ScoreDto : megjeleníti
    Flood ..> GameModel : létrehozza
    Flood ..> JdbcScoreRepository : létrehozza
    Flood ..> GameWindow : létrehozza
```

Jelölések: `*--` kompozíció (a `GameModel` hozza létre és birtokolja a `Board`-ot, új játéknál újat készít), `o--` aggregáció (a feliratkozók a modelltől függetlenül léteznek), `-->` asszociáció (mezőben tárolt hivatkozás), `..>` függőség (csak használja / létrehozza), `..|>` megvalósítás, `--|>` öröklés.

---

## 4. Szekvenciadiagramok

### 4.1 A játékos egy mezőre kattint

```mermaid
sequenceDiagram
    actor J as Játékos
    participant BV as BoardView
    participant GM as GameModel
    participant B as Board
    participant GW as GameWindow

    J->>BV: kattintás az (r, c) mezőre
    BV->>GM: select(r, c)
    alt over == true
        GM-->>BV: (nem történik semmi)
    else játék folyik
        GM->>B: flood(colorAt(r, c))
        alt a terület már ilyen színű
            B-->>GM: false – nem lépés
        else
            Note right of B: a terület (BFS a (0, 0)-ból)<br/>új színt kap
            B-->>GM: true
            GM->>GM: steps++
            GM->>GW: gameChanged()
            GW->>BV: refresh()
            BV->>GM: getState()
            GM-->>BV: GameStateDto (pillanatkép)
            GW->>GW: állapotsor frissítése a DTO-ból
            GM->>GM: checkEnd()
            alt a tábla egyszínű
                GM->>GW: gameWon(steps, seconds)
            else steps == lépéskorlát
                GM->>GW: gameLost(steps, seconds)
            end
        end
    end
```

### 4.2 Eltelik egy másodperc (Timer), festékcsepp

```mermaid
sequenceDiagram
    participant T as javax.swing.Timer
    participant GM as GameModel
    participant B as Board
    participant GW as GameWindow

    T->>GM: tick()   [1000 ms-onként, az EDT-n]
    alt over == true
        GM-->>T: (nem történik semmi)
    else játék folyik
        GM->>GM: elapsedSeconds++
        opt elapsedSeconds % 15 == 0
            GM->>B: region()
            GM->>GM: véletlen mező a területen kívül,<br/>véletlen új szín (nem a régi)
            GM->>B: paint(r, c, szín)
            GM->>GW: paintDropped(r, c)
            GW->>GW: üzenet: "Paint drop: ..."
        end
        GM->>GW: gameChanged()
        GM->>GM: checkEnd()
    end
```

### 4.3 Győzelem, mentés, toplista, új játék

```mermaid
sequenceDiagram
    actor J as Játékos
    participant GW as GameWindow
    participant SD as ScoreDialog
    box backend
    participant GM as GameModel
    participant LB as Leaderboard
    participant SR as JdbcScoreRepository
    end
    participant DB as flood.db

    Note over GW: gameWon → timer.stop(), invokeLater(handleWin)
    loop amíg a név érvénytelen (askName)
        GW->>J: showInputDialog("Congratulations … Enter your name …")
        J-->>GW: "Anna"
        GW->>GW: strip(), GameModel.isValidName(név)
    end
    alt nem Cancel
        GW->>GM: saveScore(new SaveScoreRequest("Anna"))
        Note right of GM: nyert? még nem mentett?<br/>méret, steps, seconds: a saját állapotából
        GM->>LB: save("Anna", méret, steps, seconds)
        LB->>SR: save(new Score("Anna", n, steps, seconds, most))
        SR->>DB: INSERT INTO flood_scores …
        GW->>SD: new ScoreDialog(…).show()
        SD->>GM: topScores(méret)
        GM->>LB: top(méret)
        LB->>SR: findTop(n, 10)
        SR->>DB: SELECT … ORDER BY steps, seconds LIMIT 10
        SR-->>LB: List<Score> (modell)
        LB-->>GM: List<ScoreDto> (helyezéssel)
        GM-->>SD: List<ScoreDto>
        J->>SD: Close
    end
    GW->>GM: newGame(aktuális méret)
    GW->>GW: boardView.rebuild(), pack(), timer.restart()
```

**Miért `invokeLater`?** A `gameWon` és a `gameLost` értesítés a `model.select()` (vagy `tick()`) **belsejéből** érkezik. Ha itt rögtön modális ablakot nyitnánk, majd `newGame()`-et hívnánk, a modell a saját, még be nem fejezett metódusa közben kapna új játékot. Az `invokeLater` a párbeszédet a mostani esemény feldolgozása **utánra** ütemezi. Az órát viszont azonnal leállítjuk, hogy a párbeszéd alatt ne teljen az idő.

### 4.4 A játék állapotai

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Fut : newGame(size)
    Fut --> Fut : select(r, c), tick()
    Fut --> Nyert : egyszínű a tábla
    Fut --> Vesztett : elfogyott a lépéskorlát
    Nyert --> Mentve : saveScore(...)
    Nyert --> [*]
    Mentve --> [*]
    Vesztett --> [*]
```

A **Nyert**, a **Mentve** és a **Vesztett** állapotban a modell nem fogad el több lépést (`select` és `tick` nem csinál semmit); a záró állapotból a nézet új játékot indít (`newGame(size)`, vissza a **Fut** állapotba). Győzelemkor és vereségkor a modell értesít (`gameWon(steps, seconds)`, `gameLost(steps, seconds)`). Új játékot a menüből bármelyik állapotban lehet kezdeni.

---

## 5. Adatbázis

SQLite, egy fájl: `flood.db` a program munkakönyvtárában. NetBeansben, IntelliJ-ben és VS Code-ban ez a projekt mappája, `java -jar`-ral az aktuális könyvtár. A táblát a program hozza létre (*code first*), az első mentéskor vagy lekérdezéskor. Minden SQL a `JdbcScoreRepository`-ban van; minden művelet saját kapcsolatot nyit és zár. A tábla neve az alkalmazás nevével kezdődik (`flood_scores`): MySQL-nél egy adatbázisban (`progtech`) több program táblái is lehetnek, és egy általános `scores` név ütközne egy másik program azonos nevű, de más oszlopú táblájával.

```sql
CREATE TABLE IF NOT EXISTS flood_scores (
    id         INTEGER   PRIMARY KEY AUTOINCREMENT,
    name       TEXT      NOT NULL CHECK (length(name) BETWEEN 1 AND 30),
    board_size INTEGER   NOT NULL CHECK (board_size IN (6, 10, 14)),
    steps      INTEGER   NOT NULL CHECK (steps >= 0),    -- a pontszám: kevesebb a jobb
    seconds    INTEGER   NOT NULL CHECK (seconds >= 0),  -- játékidő másodpercben
    played_at  TIMESTAMP NOT NULL                        -- a mentés időpontja
);

-- mentés
INSERT INTO flood_scores (name, board_size, steps, seconds, played_at) VALUES (?, ?, ?, ?, ?);

-- toplista egy méretre
SELECT name, board_size, steps, seconds, played_at
  FROM flood_scores
 WHERE board_size = ?
 ORDER BY steps ASC, seconds ASC, id ASC
 LIMIT ?;
```

Az időpontot a backend adja (`LocalDateTime`), a tároló `setTimestamp`-pel írja és `getTimestamp`-pel olvassa vissza. Hogy az adatbázis milyen formában tárolja, az a Java-oldalnak mindegy.

```mermaid
erDiagram
    FLOOD_SCORES {
        INTEGER id PK
        TEXT name
        INTEGER board_size
        INTEGER steps
        INTEGER seconds
        TIMESTAMP played_at
    }
```

A feladat SQLite-ot vagy MySQL-t enged; ez a megoldás SQLite-ot használ. **MySQL-lel** csak a kapcsolódás és egy-két SQL-részlet más, a Java-kód többi része (a `PreparedStatement`-ek, a `ResultSet` feldolgozása, a backend, a nézet) ugyanaz:

| | MySQL | SQLite |
|---|---|---|
| URL | `jdbc:mysql://localhost:3306/progtech` | `jdbc:sqlite:flood.db` |
| felhasználó, jelszó | kell (`progtech` / `progtech`) | nem kell |
| szerver / Docker | kell | nem kell, egyetlen fájl |
| tábla létrehozása | a program, `CREATE TABLE IF NOT EXISTS` (vagy kivételesen a `mysql-elokeszites.sql`) | a program, `CREATE TABLE IF NOT EXISTS` |
| automatikus azonosító | `id INT AUTO_INCREMENT PRIMARY KEY` | `id INTEGER PRIMARY KEY AUTOINCREMENT` |
| szöveg hossza (a `CHECK`-ben) | `CHAR_LENGTH(name)` (a `LENGTH` bájtot számol) | `length(name)` |
| meghajtó | `com.mysql:mysql-connector-j` | `org.xerial:sqlite-jdbc` (1 jar, nincs további függősége) |

### 5.1 Védelmek

Annyi, amennyi egy ilyen programban észszerű. Mindegyik egy-két sor.

| Mi ellen | Hogyan | Hol |
|---|---|---|
| A nézet közvetlenül az adatbázishoz nyúl | a nézet csak a backendet (`GameModel`) hívja, DTO-t kap és küld; a `view` csomag a `persistence`-t és a `java.sql`-t nem importálja, a `Leaderboard` és a `Board` csomagszintű | `GameWindow`, `ScoreDialog`, `GameModel` |
| A felület hamis eredményt ment | a mentési kérés (`SaveScoreRequest`) csak a nevet hozza; a méretet, a lépésszámot és az időt a backend a saját megnyert játékából veszi; befejezetlen, elvesztett vagy már elmentett játék nem menthető | `GameModel.saveScore` |
| A nézet átírja a játék állását | a nézet csak megváltoztathatatlan pillanatképet kap (`GameStateDto`, mély másolat) | `GameModel.getState`, `GameStateDto` |
| **SQL injection** | minden érték `PreparedStatement` `?` paraméterként megy (a `LIMIT` is), az SQL szövegébe soha nem fűzünk felhasználói adatot | `JdbcScoreRepository.save`, `findTop` |
| Hibás / furcsa név | **fehérlista:** 1–30 karakter, betű (ékezetes is), számjegy, szóköz, `. _ ' -`. A nézet levágja a szóközöket (`strip`), és amíg a név nem jó, újra kérdez | `Leaderboard.isValidName` (a nézetnek: `GameModel.isValidName`), `GameWindow.askName` |
| **Swing HTML-megjelenítés** | egy `<html>…` kezdetű név a `JTable` cellájában HTML-ként jelenne meg. A fehérlista nem enged `<`-t, így ez nem fordulhat elő | `Leaderboard` |
| Hibás sor az adatbázisban | `NOT NULL` és `CHECK` megszorítások. Ha a Java oldali ellenőrzés elmaradna, az adatbázis akkor sem fogad el hibás sort (pl. 7-es táblaméretet) | `CREATE TABLE` |
| Nyitva maradt erőforrások | minden művelet saját kapcsolatot nyit, és `try-with-resources` zárja a `Connection`-t, a `Statement`-et és a `ResultSet`-et is | `JdbcScoreRepository` |
| Elérhetetlen adatbázis | a tároló a `SQLException`-t `StorageException`-né csomagolja; a nézet hibaüzenetet mutat, a játék megy tovább | `JdbcScoreRepository`, `GameWindow`, `ScoreDialog` |

Az aposztróf (`O'Neil`) **szándékosan megengedett**: jól mutatja, hogy az injection ellen a `PreparedStatement` véd, nem a karakterek tiltása.

---

## 6. Esemény–eseménykezelő párosítások

| Esemény | Forrás | Kezelő | Tevékenység |
|---|---|---|---|
| Kattintás egy mezőre | `BoardView` gombja (`ActionEvent`) | lambda a `createButton`-ben: `model.select(row, col)` | a modell elárasztja a területet, lépést számol, értesít, győzelmet / vereséget vizsgál; a nézet a `gameChanged` értesítésre új `GameStateDto`-t kér, és abból frissít |
| Game ▸ New game ▸ 6x6 / 10x10 / 14x14 | `JMenuItem` (`ActionEvent`) | `GameWindow.startNewGame(size)` | óra leáll, új tábla, a gombrács újraépül, `pack()`, óra újraindul |
| Game ▸ High scores | `JMenuItem` | `GameWindow.showScores()` | az óra megáll, megnyílik a `ScoreDialog` (modális), bezárás után az óra megy tovább |
| Game ▸ Exit, az ablak bezárása | `JMenuItem`, `JFrame.EXIT_ON_CLOSE` | `System.exit(0)` | kilépés |
| Eltelt 1 másodperc | `javax.swing.Timer` (`ActionEvent`) | lambda: `model.tick()` | idő++, 15 mp-enként festékcsepp, értesítés, győzelemvizsgálat |
| A modell megváltozott | `GameModel` → `GameListener.gameChanged()` | `GameWindow.gameChanged()` | gombszínek (`BoardView.refresh()`) és állapotsor frissítése |
| Festékcsepp | `GameModel` → `GameListener.paintDropped(r, c)` | `GameWindow.paintDropped(r, c)` | piros üzenet az állapotsorban |
| Győzelem | `GameModel` → `GameListener.gameWon(steps, s)` | `GameWindow.gameWon(…)` → `invokeLater(handleWin)` | óra leáll, név bekérése, mentés a backenddel, toplista, új játék |
| Vereség | `GameModel` → `GameListener.gameLost(steps, s)` | `GameWindow.gameLost(…)` → `invokeLater(handleLoss)` | óra leáll, üzenet, új játék |
| Méret választása a toplistán | `ScoreDialog` `JComboBox` (`ActionEvent`) | `ScoreDialog.load(size)` | a táblázat újratöltése az adott méret top 10-ével, a backendtől |
| Close gomb a toplistán | `JButton` | `dialog.dispose()` | a toplista bezárul |

---

## 7. A szintek

A feladat szintjei egymásra épülnek, és a megoldás is így készült: minden szint az előzőt bővíti. A `Szintek` mappában mindegyik állapot külön, önállóan futtatható projekt; a [`Szintek/README.md`](Szintek/README.md) részletesen leírja, mi kerül be az egyes szinteken.

| Szint | Mit tud | Osztályok |
|---|---|---|
| 2 – Elégséges | 10 × 10-es alapjáték: kattintás, lépésszám, győzelem, új játék | `Flood`, `GameWindow` (a szabályok is itt) |
| 3 – Közepes | Model-View, három pályaméret | + `model`: `Board`, `BoardSize`, `GameListener`, `GameModel`; `view`: `GameWindow`, `BoardView` |
| 4 – Jó | mentés SQLite-ba, toplista felugró ablakban, DTO-határ | + `GameStateDto`, `Leaderboard`, `Score`, `ScoreDto`, `SaveScoreRequest`, `ScoreRepository`, `StorageException`, `persistence.JdbcScoreRepository`, `view.ScoreDialog` |
| 5 – Jeles | Timer, lépéskorlát és vereség, festékcsepp, idő a toplistán, méretválasztó | `Flood/` – ugyanazok az osztályok, bővítve |

---

## 8. Futtatás

**JDK 21 vagy újabb** kell. A nyelvi szint a minimum, Java 21 (`maven.compiler.release`); a projekt minden újabb JDK-n is fordul és fut. Régebbi JDK-val a `maven-enforcer-plugin` érthető hibaüzenettel állítja le a buildet. A fordító minden figyelmeztetést kér (`-Xlint:all`), és egyet sem ad.

Minden projekt (a `Flood` és a `Szintek` alatti három is) sima Maven-projekt, ezért NetBeansben, IntelliJ IDEA-ban és VS Code-ban is ugyanúgy, beállítás nélkül megnyitható, Windowson, macOS-en és Linuxon is. Mindig **a projekt mappáját** nyisd meg (ahol a `pom.xml` van), ne a `ZH-minta` mappát.

**NetBeans:** *File ▸ Open Project* → a projekt mappája → *Run* (F6). Az `nbactions.xml` megmondja a főosztályt.

**IntelliJ IDEA:** *File ▸ Open* → a projekt mappája → *Trust Project*. A futtatási konfiguráció (**Flood**) a `.run/` mappából magától megjelenik a felső eszköztáron, a *Run* (Shift+F10) ezt indítja. Ha az IntelliJ nem találja a JDK-t: *File ▸ Project Structure ▸ Project ▸ SDK* → egy 21-es vagy újabb JDK.

**VS Code:** *File ▸ Open Folder…* → a projekt mappája. Ha még nincs telepítve, a VS Code felajánlja az *Extension Pack for Java* bővítményt. A *Run ▸ Run Without Debugging* (Ctrl+F5) a `.vscode/launch.json` **Flood** beállítását indítja.

**Natív hozzáférés:** az sqlite-jdbc natív könyvtárat tölt be, amit JDK 22-től engedélyezni kell (`--enable-native-access=ALL-UNNAMED`), különben a program figyelmeztetést ír ki. Ez minden indítási módhoz be van állítva: NetBeans (`nbactions.xml`), IntelliJ (`.run/Flood.run.xml`), VS Code (`.vscode/launch.json`, `.vscode/settings.json`), `mvn exec:java` (`.mvn/jvm.config`), `java -jar` (`Enable-Native-Access` a jar manifestjében).

**Parancssor** (a projekt mappájából):

```bash
mvn compile exec:java          # futtatás
mvn package                    # target/flood-1.0-SNAPSHOT.jar + target/lib/sqlite-jdbc-….jar
java -jar target/flood-1.0-SNAPSHOT.jar
```
