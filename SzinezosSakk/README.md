# Színezős sakk – hivatalos minta-ZH mintamegoldással

Ez a mappa a **hivatalos minta félév végi géptermi ZH** a feladatlappal és a mintamegoldással. A felépítése, a szintjei és a terjedelme olyan, mint az igazi ZH-é, így gyakorlásra is használható: először próbáld meg magad megoldani a feladatlap alapján, és csak utána nézd meg a megoldást.

| Mi | Hol |
|---|---|
| a hivatalos feladatlap | [`FELADAT.pdf`](FELADAT.pdf), szövegként: [`FELADAT.md`](FELADAT.md) |
| a mellékelt képek (a bástyák) | [`castle-white.png`](castle-white.png), [`castle-black.png`](castle-black.png) |
| a teljes (jeles) megoldás | [`ColoringChess/`](ColoringChess/) |
| az elégséges, a közepes és a jó szint állapota külön-külön | [`Szintek/`](Szintek/), leírás: [`Szintek/README.md`](Szintek/README.md) |
| MySQL-szerver előkészítése (Workbench, XAMPP) | [`mysql-elokeszites.sql`](mysql-elokeszites.sql) |
| ez a leírás, és a diagramok külön is | `README.md`, `README.pdf`, [`uml/`](uml/) |

A ZH-hoz kiinduló projektként a repó [`ZH-kiindulo`](../ZH-kiindulo/) mappája használható; a mintamegoldás is abból indult (ugyanaz a `pom.xml`, `nbactions.xml`, `.run/`, `.vscode/` beállítás, csak a nevek mások). **A ZH-n tesztet nem kell írni**, ezért a mintamegoldás sem tartalmaz teszteket: csak azt, amit a feladat kér.

**Projekt:** `coloringchess` (Maven, JDK 21 vagy újabb, Swing, SQLite)

**Funkciók (jeles szint):**

- 4 × 4, 6 × 6 és 8 × 8 méretű tábla, a méret új játéknál a menüből választható; a két bástya a mellékelt képekkel
- a soron következő bástya lehetséges célmezői zöld kerettel kiemelve; kattintásra a bástya odalép, a megtett út a játékos színére színeződik
- a játék végén győzelem vagy döntetlen; győzelemnél a győztes nevének bekérése, a pontszáma eggyel nő az adatbázisban, majd automatikusan új játék
- toplista menüből, előugró ablakban: a 10 legtöbbet nyert játékos
- n darab véletlenszerűen elhelyezett blokkolt mező, egyperces játékidő (`javax.swing.Timer`), a hátralévő idő az állapotsorban; ha lejár, üzenet és új játék
- háromrétegű felépítés: nézet, modell (backend), perzisztencia; a nézet egyetlen backend-objektumot (`GameModel`) hív, és vele csak DTO-kon keresztül cserél adatot, az adatbázist sosem éri el közvetlenül

![A játék ablaka](uml/window.png)

---

## 1. A játék elemzése

### 1.1 Szabályok

A feladatlap szabályai, és ahol a feladatlap nem mond semmit, ott a megoldás döntése (*dőlt betűvel*):

- A tábla n × n mező, n ∈ {4, 6, 8}, kezdetben színezetlen. *A színezetlen mezők sakktábla-mintásak (világos- és sötétszürke), hogy a tábla sakktáblára hasonlítson.*
- Két átellenes sarokban egy világos és egy sötét bástya van. *A világos (White) a bal alsó, a sötét (Black) a jobb felső sarokból indul, mint a sakkban az a1 és a h8 bástya. A kezdőmezőjük már a gazdájuk színét kapja: a bástya ott áll.*
- A játékosok felváltva lépnek a saját bástyájukkal, vízszintesen vagy függőlegesen, tetszőleges hosszan. *A sakkhoz hasonlóan a világos kezd.*
- A bástyák nem léphetnek egymásra. *És a sakkhoz hasonlóan át sem ugorhatják egymást: ez már az elégséges szinttől így van, nem csak a jelesnél, ahol a feladatlap külön kimondja. Ha átugorhatná, a másik bástya alatti mezőt is át kellene színeznie, ami értelmetlen.*
- A bástya által megtett út a játékos színére színeződik. *Az út a célmezővel együtt értendő, és az ellenfél mezőit is átszínezi: így a játék nem csak a színezetlen mezőkért folyik.*
- A játék akkor ér véget, amikor minden mező színt kapott (a jeles szinten: minden nem blokkolt mező). Az nyer, akinek több mezője van; egyenlőség esetén döntetlen.
- **Jeles szint:** n darab blokkolt mező; ezekre és a másik bástyára nem lehet lépni, sem rajtuk áthaladni. Egy játék egy percig tart; ha lejár az idő, *győztes nincs, és pont sem jár*.
- **Pontszám:** a győztes neve mellé az adatbázisban egy szám tartozik, a győzelmei száma; minden győzelem eggyel növeli. *Döntetlennél és lejárt időnél nem kérünk nevet.*

### 1.2 A lépések kiszámítása

A bástya lehetséges lépéseit (`Board.legalMoves`) a négy irányban (fel, le, balra, jobbra) egyesével lépkedve gyűjtjük, amíg a táblán belül, szabad mezőn vagyunk: a tábla széle, egy blokkolt mező vagy a másik bástya megállítja az adott irányt. Így egyetlen ciklus kezeli a „csak egyenesen”, a „nem léphet a másikra” és a „nem haladhat át” szabályt is, és a lista egyben azt is megmondja, mely mezőket kell a nézetnek kiemelnie.

A lépés (`Board.move`) a kiinduló mezőtől a célmezőig lépked (`Integer.signum`-mal számolt iránnyal), és minden érintett mezőt a játékos színére állít. A lépés szabályosságát a modell ellenőrzi (`select`): ha a kattintott mező nincs a lehetséges lépések között, nem történik semmi.

### 1.3 A blokkolt mezők, és ha egy bástya nem tud lépni

A blokkolt mezőket a modell sorsolja (`Board.create`): a bástyák kezdőmezőin kívüli mezőket megkeveri (`Collections.shuffle`), és az első n-et blokkolja. Ezzel két gond lehet, mindkettőt kezelni kell, különben a játék elakadhat:

1. **Körbezárt szabad mező.** Ha a blokkolt mezők (és a tábla széle) egy szabad mezőt teljesen körbezárnak, arra soha nem léphet bástya, a tábla soha nem telik meg, és a játék soha nem ér véget. Ezért a sorsolás után egy szélességi bejárással (BFS) megnézzük, hogy a szabad mezők összefüggők-e (oldalszomszédokon át egymásból elérhetők); ha nem, újra sorsolunk (`Board.isConnected`). Kis táblán, n blokkolt mezővel ez ritka, legfeljebb néhány újrasorsolás.
2. **Bezárt bástya.** Játék közben előfordulhat, hogy a soron következő bástyát a blokkolt mezők, a tábla széle és a másik bástya körbezárják, így nem tud lépni. Ekkor **kimarad**, és újra az előző játékos lép; az állapotsor ezt pirossal jelzi (`Black cannot move, White moves again`). Hogy *mindkét* bástya egyszerre ne tudjon lépni, azt az összefüggő szabad mezők garantálják; a modell ezt az esetet is kezeli (a játék véget ér), de a gyakorlatban nem fordul elő.

Blokkolt mezők nélkül (2–4. szint) egyik helyzet sem fordulhat elő: a sarokban álló bástyának is van legalább egy szabad szomszédja.

### 1.4 Felhasználói felület

```
┌─ Coloring Chess ──────────────────────────────────────────┐
│ Game                                                       │  Game ▸ New game ▸ 4x4 / 6x6 / 8x8
├────────────────────────────────────────────────────────────┤       High scores
│ ░░ ▓▓ ░░ ██ ░░ ▓▓ BR ▒▒                                    │       ───────────
│ ▓▓ ░░ ▓▓ ██ ▓▓ ░░ ▓▓ ▒▒                                    │       Exit
│ ...                                                        │
│ ▒▒ ▒▒ ▒▒ WR ▒▒ ░░ ▓▓ ░░                                    │
├────────────────────────────────────────────────────────────┤
│ Turn: White   White: 10   Black: 11   Time left: 00:56     │
│ Black cannot move, White moves again                       │  (piros, csak ha egy bástya kimarad)
└────────────────────────────────────────────────────────────┘
```

- **Színek:** a világos játékos mezői sárgák, a sötétéi kékek, a blokkolt mezők majdnem feketék, a színezetlenek sakktábla-mintásak. A soron következő bástya lehetséges célmezőit zöld keret jelzi. (A vázlatban `WR` és `BR` a két bástya, a valódi ablakban a mellékelt képek.)
- **A tábla mérete:** képpontban mindig ugyanakkora (480 × 480), a mezők mérete igazodik az n-hez (8 × 8-nál 60, 4 × 4-nél 120 képpont); a bástyák képét a program a mező méretére kicsinyíti.
- **Győzelem:** `JOptionPane.showInputDialog` gratulál (ki nyert, hány mezővel), és bekéri a győztes nevét. Érvénytelen névnél (lásd [5.1](#51-védelmek)) figyelmeztet, és újra kérdez. Cancel esetén nem ment. A névbekérő ablak bezárása után új játék indul ugyanazzal a mérettel.
- **Döntetlen, lejárt idő:** üzenet (`Draw! ...`, `Time is up! ...`), utána új játék ugyanazzal a mérettel.
- **Toplista:** modális ablak, `JTable` (#, Name, Wins), a 10 legtöbbet nyert játékos. Amíg nyitva van, **az óra áll**.
- A felület és a hibaüzenetek szövegei angolok és ékezet nélküliek, így minden rendszeren és az IDE-k konzolján is ugyanúgy jelennek meg.
- A program a Swing saját, minden rendszeren egyforma kinézetét (Metal) használja: a macOS saját kinézete a gombok háttérszínét nem rajzolná ki, a tábla fehér maradna.

---

## 2. Architektúra

Háromrétegű felépítés: nézet (frontend) → modell (backend) → perzisztencia. A függőségek **csak lefelé** mutatnak: a modell semmit nem tud a felületről, és SQL-t sem tartalmaz.

**A backend egy egység, egyetlen belépési ponttal: a `GameModel`-lel.** A nézet csak ezt az egy objektumot kapja és hívja, a játékhoz és a toplistához is. A toplista szabályai (`Leaderboard`), a tárolás (`ScoreRepository`, `JdbcScoreRepository`) és a tábla (`Board`) a backend belső ügye, a nézet nem is látja őket (a `Board` és a `Leaderboard` csomagszintű). **Az adatbázis a backend része: a nézet sosem hívja közvetlenül**, a győzelmet is a `GameModel` menti. Ha a Swing felületet lecseréljük (konzolra, webre, JavaFX-re), a játék szabályai és a toplista együtt, változatlanul mennek tovább.

**A határon csak DTO-k mennek át**, mint egy valódi alkalmazásban a frontend és a szerver között:

| Irány | Mi megy át | Példa |
|---|---|---|
| nézet → backend | **parancsok** egyszerű értékekkel | `select(row, col)`, `tick()`, `newGame(size)` |
| nézet → backend | **kérés-DTO** | `saveScore(new SaveScoreRequest(name))` |
| backend → nézet | a játék állapota **pillanatkép-DTO-ként** | `getState()` → `GameStateDto` |
| backend → nézet | a toplista **DTO-kként** | `topScores()` → `List<ScoreDto>` |
| backend → nézet | értesítések egyszerű értékekkel (observer) | `gameChanged()`, `gameWon(winner, w, b)`, `gameDrawn(w, b)`, `timeUp()` |

A `Player`, a `CellState`, a `Position` és a `BoardSize` egyszerű, változtathatatlan értéktípusok (enumok, record), ezek a DTO-kban is szerepelnek.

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
        B["Board<br/>bástyák, lépések, színezés"]
        BS["Player, CellState,<br/>Position, BoardSize"]
        GL[/"GameListener<br/>interfész"/]
        LB["Leaderboard<br/>addWin, top → ScoreDto<br/>modell: Score"]
        SR[/"ScoreRepository<br/>interfész"/]
    end
    subgraph persistence["persistence – PERZISZTENCIA (JDBC, SQL)"]
        JSR["JdbcScoreRepository<br/>CREATE TABLE, UPDATE, INSERT, SELECT"]
    end
    DB[(coloringchess.db<br/>SQLite)]

    GW -->|"tick, newGame,<br/>saveScore(SaveScoreRequest)"| GM
    BV -->|"select,<br/>getState() → GameStateDto"| GM
    SD -->|"topScores()<br/>→ List&lt;ScoreDto&gt;"| GM
    GM -. értesít .-> GL
    GW -. megvalósítja .-> GL
    GM -->|"addWin, top"| LB
    GM --> B
    GM --> BS
    LB -->|"addWin(name), findTop(10)"| SR
    JSR -. megvalósítja .-> SR
    JSR -->|JDBC| DB
```

| Réteg | Csomag | Feladat | Mit **nem** csinál |
|---|---|---|---|
| Nézet (frontend) | `coloringchess.view` | ablak, menü, gombok, bástyaképek, Timer, párbeszédablakok; csak a `GameModel`-t hívja, a kapott DTO-kat (`GameStateDto`, `ScoreDto`) jeleníti meg, mentéskor `SaveScoreRequest`-et küld | nem tárol játékállapotot, nem dönti el, hova léphet a bástya és ki nyert; a `Board`-ot, a `Score`-t, a `Leaderboard`-ot, a tárolót, a `persistence` csomagot és a `java.sql`-t nem ismeri |
| Modell (backend) | `coloringchess.model` | a backend belépési pontja (`GameModel`): a játék szabályai, állapota, lépés, kimaradás, idő, győzelem, döntetlen, a győzelem mentése és a toplista; a határon átmenő DTO-k; belül: a tábla (`Board`), a toplista szabályai (`Leaderboard`), a tárolt sor modellje (`Score`), a tárolás elvárt felülete (`ScoreRepository`) és hibája (`StorageException`) | nem rajzol, nem időzít magától; nincs benne `javax.swing`, `java.awt`, `java.sql` |
| Perzisztencia | `coloringchess.persistence` | a `ScoreRepository` megvalósítása (`JdbcScoreRepository`): tábla létrehozása, a pontszám növelése, a legjobbak lekérdezése; **az egyetlen osztály, amiben SQL van** | nem tud a játékról és a felületről; a nézet nem hívja |

A rétegeket a `main` (`ColoringChess`) köti össze: `new GameWindow(new GameModel(new JdbcScoreRepository("coloringchess.db")))`. Ez az egyetlen hely, ahol a konkrét tároló kiválasztódik (az iparban ezt *composition root*-nak hívják; nagyobb programban egy DI-keretrendszer, pl. a Spring végzi). MySQL-re váltáskor csak a tároló osztály és ez a sor változik.

**Hol van a Timer, és miért ott?** A `javax.swing.Timer` Swing-osztály, ezért a nézetben van. Másodpercenként meghívja a `model.tick()`-et. A modell **számolja** a hátralévő időt, és **dönti el**, mikor járt le. A Swing-féle Timer az eseménykezelő szálon (EDT) fut, így a modellt és a felületet nyugodtan módosíthatja (a `java.util.Timer` külön szálon futna).

**Miért nem hívja a nézet az adatbázist?** Mert az adatbázis a backend belső ügye. Győzelemkor a nézet csak a nevet küldi (`model.saveScore(new SaveScoreRequest(name))`); hogy volt-e győztes, azt a `GameModel` a saját, véget ért játékából tudja, így a felület nem adhat pontot egy döntetlen, félbehagyott vagy lejárt idejű játékért. Egy játék győzelme csak egyszer menthető (különben `IllegalStateException`). Az ellenőrzés sorrendje olyan, mint egy szerveres API-nál: előbb a kérés tartalma (hiányzó kérés, érvénytelen név: `IllegalArgumentException`, mint a HTTP 400), csak utána a játék állapota (`IllegalStateException`, mint a 409).

**Miért pillanatkép a játék állapota?** A nézet nem a modell gettereit hívja egyenként, és nem kapja meg a `Board`-ot sem: a `getState()` egy `GameStateDto`-t ad, amely a mezőket, a bástyák helyét, a soron következő játékost, a lehetséges lépéseit és az állapotsor adatait egyben tartalmazza. A DTO **megváltoztathatatlan** (immutable): a listák mély másolatok (`List.copyOf`), így a nézet akkor sem tudná a játék állását módosítani, ha akarná. A játékot csak a parancsok (`select`, `tick`, `newGame`) léptetik. Mivel a lehetséges lépéseket is a modell adja, a nézetnek a bástya szabályait sem kell ismernie: csak kiemeli a kapott mezőket.

**Modell és DTO.** A `Score` a **modell**: a tábla egy sora (`name`, `wins`), ezzel dolgozik a backend és a tároló. A `ScoreDto` a **DTO**: amit a nézet kap (`rank`, `name`, `wins`). A helyezést a tábla nem tárolja, a backend számolja (`Leaderboard.toDto`).

**Miért interfész a tároló?** A `Leaderboard` a `ScoreRepository` interfészt ismeri, nem a JDBC-s osztályt; a konkrét tárolót a `GameModel` konstruktora kapja. A `SQLException`-t a tároló `StorageException`-né csomagolja (ez a `model` csomagban van), így a nézet nem függ a `java.sql`-től. Ha az adatbázis nem érhető el, a mentés és a toplista hibaüzenetet ad, a játék ugyanúgy megy tovább.

**Miért nem öröklődnek a nézet osztályai a Swing-osztályokból?** A `GameWindow` egy `JFrame`-et, a `BoardView` egy `JPanel`-t, a `ScoreDialog` egy `JDialog`-ot **használ** (kompozíció), nem örököl belőlük. Az `extends JFrame` is helyes megoldás, de két figyelmeztetéssel jár: a NetBeans jelzi, hogy a konstruktor felülírható metódust hív (`add`, `pack` …), a VS Code (és az Eclipse) pedig, hogy a szerializálható osztályból hiányzik a `serialVersionUID`. Kompozícióval egyik sem jön elő, és a `pom.xml` a teljes `-Xlint:all` mellett is figyelmeztetésmentesen fordul. A konstruktorban feliratkozó vagy saját metódust hívó osztályok `final`-ok, ezért a javac `this-escape` figyelmeztetése sem jön elő.

**Honnan jönnek a képek?** A mellékelt `castle-white.png` és `castle-black.png` a projektben a `src/main/resources/images` mappában van. A Maven a `target/classes`-ba és a jarba is bemásolja őket, a program pedig erőforrásként tölti be (`getResourceAsStream("/images/castle-white.png")`), nem fájlútvonalról. Így minden IDE-ben, a munkakönyvtártól függetlenül és `java -jar`-ral is ugyanúgy megtalálja. Ha egy kép hiányzik, a program érthető hibaüzenettel áll le (`Missing image: ...`).

### Fájlok

```
SzinezosSakk/
├── FELADAT.pdf                     a hivatalos feladatlap
├── FELADAT.md                      ugyanez szövegként, kiegészítésekkel (kiinduló projekt, MySQL)
├── castle-white.png, castle-black.png   a mellékelt képek
├── README.md, README.pdf           ez a leírás
├── mysql-elokeszites.sql           MySQL Docker nélkül (Workbench, XAMPP): adatbázis, felhasználó, tábla
├── uml/                            a diagramok külön is (.mmd forrás, .svg, .png) és az ablak képe
├── Szintek/                        az elégséges, a közepes és a jó szint állapota (ld. Szintek/README.md)
│   ├── 2-elegseges/
│   ├── 3-kozepes/
│   └── 4-jo/
└── ColoringChess/                  a teljes (jeles) megoldás
    ├── pom.xml                     Maven: sqlite-jdbc, futtatható jar, JDK 21+ ellenőrzés
    ├── nbactions.xml               NetBeans Run (F6) beállítás
    ├── .run/ColoringChess.run.xml  IntelliJ IDEA futtatási beállítás
    ├── .vscode/                    VS Code futtatási beállítás (launch.json, settings.json, extensions.json)
    ├── .mvn/jvm.config             natív hozzáférés az "mvn exec:java"-hoz
    ├── .gitattributes, .gitignore  LF sorvégek minden rendszeren; a build- és IDE-fájlok kizárása
    └── src/main/
        ├── resources/images/       castle-white.png, castle-black.png
        └── java/coloringchess/
            ├── ColoringChess.java  main: a rétegek létrehozása és összekötése (composition root)
            ├── model/              MODELL (backend)
            │   ├── Player.java     enum: WHITE, BLACK (a másik játékos, a mezők színe)
            │   ├── CellState.java  enum: EMPTY, WHITE, BLACK, BLOCKED
            │   ├── Position.java   record: egy mező helye (sor, oszlop)
            │   ├── BoardSize.java  enum: 4x4, 6x6, 8x8
            │   ├── Board.java      a tábla: bástyák, lépések, színezés, blokkolt mezők (csomagszintű)
            │   ├── GameListener.java   a modell értesítései (observer)
            │   ├── GameModel.java  a backend belépési pontja: lépés, kimaradás, idő, a játék vége, mentés, toplista
            │   ├── GameStateDto.java   record, DTO: a játék állapota pillanatképként
            │   ├── Leaderboard.java    a toplista szabályai (csomagszintű): név-ellenőrzés, győzelem mentése, top 10 DTO-ként
            │   ├── SaveScoreRequest.java  record, kérés-DTO: a nézettől érkező név
            │   ├── Score.java      record, a modell: a tábla egy sora
            │   ├── ScoreDto.java   record, a DTO: helyezés, név, győzelmek
            │   ├── ScoreRepository.java  interfész: amit a backend a tárolótól vár
            │   └── StorageException.java  a tárolás hibája (a SQLException helyett)
            ├── persistence/        PERZISZTENCIA
            │   └── JdbcScoreRepository.java  SQLite: CREATE, UPDATE / INSERT, SELECT a legjobbak
            └── view/               NÉZET
                ├── GameWindow.java főablak, menü, állapotsor, Timer, a játék végének kezelése
                ├── BoardView.java  a gombrács, a színek, a bástyák képe, a lehetséges lépések kerete
                └── ScoreDialog.java  toplista-ablak (JTable)
```

---

## 3. UML osztálydiagramok

Az osztálydiagram három részben: egy diagramon az összes osztály A4-es oldalon olvashatatlanul kicsi lenne. A részek között a közös osztályok (pl. a `GameModel`) tagok nélkül, hivatkozásként jelennek meg.

### 3.1 A játék: modell, tábla, értesítések, DTO-k

```mermaid
classDiagram
    direction TB

    class Player {
        <<enumeration>>
        WHITE
        BLACK
        -label : String
        -cellState : CellState
        +other() Player
        +cellState() CellState
        +toString() String
    }

    class CellState {
        <<enumeration>>
        EMPTY
        WHITE
        BLACK
        BLOCKED
    }

    class Position {
        <<record>>
        row : int
        col : int
    }

    class BoardSize {
        <<enumeration>>
        SMALL
        MEDIUM
        LARGE
        -n : int
        +getN() int
        +toString() String
    }

    class Board {
        -DIRECTIONS : int[][]$
        -size : int
        -cells : CellState[][]
        -rooks : EnumMap
        -Board(size : int)
        ~create(size : int, blocked : int, random : Random) Board$
        ~getSize() int
        ~cellAt(row : int, col : int) CellState
        ~rookOf(player : Player) Position
        ~legalMoves(player : Player) List~Position~
        ~hasMoves(player : Player) boolean
        ~move(player : Player, row : int, col : int)
        ~count(state : CellState) int
        ~isFull() boolean
        -place(player : Player, position : Position)
        -isConnected() boolean
        -isInside(row : int, col : int) boolean
        -checkInside(row : int, col : int)
    }

    class GameListener {
        <<interface>>
        +gameChanged()
        +gameWon(winner : Player, whiteCells : int, blackCells : int)
        +gameDrawn(whiteCells : int, blackCells : int)
        +timeUp()
    }

    class GameModel {
        +GAME_SECONDS : int = 60$
        +MAX_NAME_LENGTH : int = 30$
        -random : Random
        -leaderboard : Leaderboard
        -listeners : List~GameListener~
        -board : Board
        -boardSize : BoardSize
        -current : Player
        -skipped : boolean
        -remainingSeconds : int
        -over : boolean
        -winner : Player
        -scoreSaved : boolean
        +GameModel(repository : ScoreRepository)
        +addListener(listener : GameListener)
        +newGame(size : BoardSize)
        +select(row : int, col : int)
        +tick()
        +getState() GameStateDto
        +saveScore(request : SaveScoreRequest)
        +topScores() List~ScoreDto~
        +isValidName(name : String) boolean$
        -finish()
        -fireGameChanged()
    }

    class GameStateDto {
        <<record>>
        boardSize : BoardSize
        cells : List~List~CellState~~
        whiteRook : Position
        blackRook : Position
        current : Player
        skipped : boolean
        legalMoves : List~Position~
        whiteCells : int
        blackCells : int
        remainingSeconds : int
        over : boolean
        +size() int
        +cellAt(row : int, col : int) CellState
        +isLegalMove(row : int, col : int) boolean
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
    GameModel --> Player : current, winner
    GameModel o-- "*" GameListener : listeners
    GameModel "1" *-- "1" Leaderboard : leaderboard
    GameModel ..> GameStateDto : létrehozza
    GameModel ..> SaveScoreRequest : fogadja
    GameModel ..> ScoreRepository : a konstruktorban kapja
    Board --> "2" Position : rooks
    Board --> CellState : cells
    Player --> CellState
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
            ~addWin(name : String)
            ~top() List~ScoreDto~
            ~toDto(rank : int, score : Score) ScoreDto$
            ~isValidName(name : String) boolean$
        }
        class Score {
            <<record>>
            name : String
            wins : int
        }
        class ScoreDto {
            <<record>>
            rank : int
            name : String
            wins : int
        }
        class ScoreRepository {
            <<interface>>
            +addWin(name : String)
            +findTop(limit : int) List~Score~
        }
        class StorageException {
            +StorageException(message : String, cause : Throwable)
        }
    }

    namespace persistence {
        class JdbcScoreRepository {
            -CREATE_TABLE : String$
            -ADD_WIN : String$
            -INSERT_PLAYER : String$
            -SELECT_TOP : String$
            -url : String
            -tableChecked : boolean
            +JdbcScoreRepository(dbFile : String)
            +addWin(name : String)
            +findTop(limit : int) List~Score~
            -connect() Connection
        }
    }

    class GameModel {
        <<ld. fent>>
    }

    GameModel "1" *-- "1" Leaderboard : leaderboard
    Leaderboard --> ScoreRepository : repository
    Leaderboard ..> ScoreDto : létrehozza
    JdbcScoreRepository ..|> ScoreRepository
    JdbcScoreRepository ..> Score : létrehozza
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
            +gameWon(winner : Player, whiteCells : int, blackCells : int)
            +gameDrawn(whiteCells : int, blackCells : int)
            +timeUp()
            -handleWin(winner : Player, whiteCells : int, blackCells : int)
            -endWithMessage(message : String, title : String)
            -askName(message : String, winner : Player) String
            -saveScore(name : String)
            -startNewGame(size : BoardSize)
            -showScores()
            -createMenuBar() JMenuBar
            -showDatabaseError(ex : StorageException)
            -formatTime(seconds : int) String$
        }
        class BoardView {
            -EMPTY_LIGHT, EMPTY_DARK : Color$
            -WHITE_COLOR, BLACK_COLOR : Color$
            -BLOCKED_COLOR, GRID, HIGHLIGHT : Color$
            -BOARD_PIXELS : int = 480$
            -whiteRookImage, blackRookImage : Image
            -model : GameModel
            -panel : JPanel
            -buttons : JButton[][]
            -whiteRookIcon, blackRookIcon : Icon
            -highlight, plain : Border
            +BoardView(model : GameModel)
            +getComponent() JComponent
            +rebuild()
            +refresh()
            -colorOf(state : CellState, row : int, col : int) Color$
            -createButton(row : int, col : int, cellSize : int) JButton
            -loadImage(path : String) Image$
        }
        class ScoreDialog {
            -COLUMNS : String[]$
            -dialog : JDialog
            -tableModel : DefaultTableModel
            +ScoreDialog(owner : JFrame, model : GameModel)
            +show()
            -load(model : GameModel)
        }
    }

    class ColoringChess {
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
    ScoreDialog ..> GameModel
    ScoreDialog ..> ScoreDto : megjeleníti
    ColoringChess ..> GameModel : létrehozza
    ColoringChess ..> JdbcScoreRepository : létrehozza
    ColoringChess ..> GameWindow : létrehozza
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
    alt over, vagy (r, c) nincs a legalMoves(current) között
        GM-->>BV: (nem történik semmi)
    else szabályos lépés
        GM->>B: move(current, r, c)
        Note right of B: a megtett út (a célmezővel együtt)<br/>a játékos színét kapja
        alt a tábla nem telt meg, és a másik bástya léphet
            GM->>GM: current = másik játékos, skipped = false
            GM->>GW: gameChanged()
        else a tábla nem telt meg, a másik bástya nem léphet
            GM->>GM: skipped = true (ugyanaz a játékos lép újra)
            GM->>GW: gameChanged()
        else a tábla megtelt
            GM->>GM: finish(): over = true, mezők megszámolása
            GM->>GW: gameChanged()
            alt az egyik játékosnak több mezője van
                GM->>GW: gameWon(winner, white, black)
            else egyenlő
                GM->>GW: gameDrawn(white, black)
            end
        end
        Note over BV,GW: a gameChanged() hatására
        GW->>BV: refresh()
        BV->>GM: getState()
        GM-->>BV: GameStateDto (pillanatkép)
        GW->>GW: állapotsor frissítése a DTO-ból
    end
```

### 4.2 Eltelik egy másodperc (Timer), lejár az idő

```mermaid
sequenceDiagram
    participant T as javax.swing.Timer
    participant GM as GameModel
    participant GW as GameWindow
    actor J as Játékos

    T->>GM: tick()   [1000 ms-onként, az EDT-n]
    alt over == true
        GM-->>T: (nem történik semmi)
    else játék folyik
        GM->>GM: remainingSeconds--
        alt remainingSeconds > 0
            GM->>GW: gameChanged()
            GW->>GW: "Time left: 00:42"
        else lejárt az idő
            GM->>GM: over = true
            GM->>GW: gameChanged()
            GM->>GW: timeUp()
            GW->>GW: timer.stop(), invokeLater(...)
            GW->>J: "Time is up! ..." (üzenet)
            J-->>GW: OK
            GW->>GM: newGame(aktuális méret)
            GW->>GW: boardView.rebuild(), timer.restart()
        end
    end
```

### 4.3 Győzelem, mentés, új játék

```mermaid
sequenceDiagram
    actor J as Játékos
    participant GW as GameWindow
    box backend
    participant GM as GameModel
    participant LB as Leaderboard
    participant SR as JdbcScoreRepository
    end
    participant DB as coloringchess.db

    Note over GW: gameWon → timer.stop(), invokeLater(handleWin)
    loop amíg a név érvénytelen (askName)
        GW->>J: showInputDialog("Congratulations … Enter the name of the winner …")
        J-->>GW: "Anna"
        GW->>GW: strip(), GameModel.isValidName(név)
    end
    alt nem Cancel
        GW->>GM: saveScore(new SaveScoreRequest("Anna"))
        Note right of GM: van győztes? még nem mentett?
        GM->>LB: addWin("Anna")
        LB->>SR: addWin("Anna")
        SR->>DB: UPDATE … SET wins = wins + 1 WHERE name = ?
        opt 0 sor változott (új játékos)
            SR->>DB: INSERT … (name, wins) VALUES (?, 1)
        end
    end
    Note over GW: a névbekérő ablak bezárult
    GW->>GM: newGame(aktuális méret)
    GW->>GW: boardView.rebuild(), pack(), timer.restart()
```

**Miért `invokeLater`?** A `gameWon`, a `gameDrawn` és a `timeUp` értesítés a `model.select()` (vagy `tick()`) **belsejéből** érkezik. Ha itt rögtön modális ablakot nyitnánk, majd `newGame()`-et hívnánk, a modell a saját, még be nem fejezett metódusa közben kapna új játékot. Az `invokeLater` a párbeszédet a mostani esemény feldolgozása **utánra** ütemezi. Az órát viszont azonnal leállítjuk, hogy a párbeszéd alatt ne teljen az idő.

### 4.4 A toplista megnyitása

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
    participant DB as coloringchess.db

    J->>GW: Game ▸ High scores
    GW->>GW: timer.stop()
    GW->>SD: new ScoreDialog(frame, model)
    SD->>GM: topScores()
    GM->>LB: top()
    LB->>SR: findTop(10)
    SR->>DB: SELECT name, wins … ORDER BY wins DESC, name LIMIT ?
    SR-->>LB: List<Score> (modell)
    LB-->>GM: List<ScoreDto> (helyezéssel)
    GM-->>SD: List<ScoreDto>
    GW->>SD: show() (modális)
    J->>SD: Close
    GW->>GW: timer.start() (ha futott)
```

### 4.5 A játék állapotai

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Fut : newGame(size)
    Fut --> Fut : select(r, c), tick()
    Fut --> Nyert : megtelt a tábla, nem egyenlő
    Fut --> Dontetlen : megtelt a tábla, egyenlő
    Fut --> LejartIdo : lejárt az idő
    Nyert --> Mentve : saveScore(...)
    Nyert --> [*]
    Mentve --> [*]
    Dontetlen --> [*]
    LejartIdo --> [*]
    Dontetlen : Döntetlen
    LejartIdo : Lejárt idő
```

A **Nyert**, a **Mentve**, a **Döntetlen** és a **Lejárt idő** állapotban a modell nem fogad el több lépést (`select` és `tick` nem csinál semmit); a záró állapotból a nézet új játékot indít (`newGame(size)`, vissza a **Fut** állapotba). A játék végén a modell értesít (`gameWon`, `gameDrawn`, `timeUp`). Új játékot a menüből bármelyik állapotban lehet kezdeni.

---

## 5. Adatbázis

SQLite, egy fájl: `coloringchess.db` a program munkakönyvtárában. NetBeansben, IntelliJ-ben és VS Code-ban ez a projekt mappája, `java -jar`-ral az aktuális könyvtár. A táblát a program hozza létre (*code first*), az első mentéskor vagy lekérdezéskor. Minden SQL a `JdbcScoreRepository`-ban van; minden művelet saját kapcsolatot nyit és zár. A tábla neve az alkalmazás nevével kezdődik (`coloringchess_scores`): MySQL-nél egy adatbázisban (`progtech`) több program táblái is lehetnek, és egy általános `scores` név ütközne egy másik program azonos nevű, de más oszlopú táblájával.

A feladat a győztes **pontszámát** kéri eggyel növelni, ezért a tábla **játékosonként egy sort** tárol: a nevet és a győzelmek számát. (Ez más, mint egy eredménylista, ahol minden játék egy új sor.)

```sql
CREATE TABLE IF NOT EXISTS coloringchess_scores (
    id   INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT    NOT NULL UNIQUE COLLATE NOCASE CHECK (length(name) BETWEEN 1 AND 30),
    wins INTEGER NOT NULL CHECK (wins >= 1)    -- a pontszám: a győzelmek száma
);

-- győzelem: a meglévő játékos pontszáma eggyel nő ...
UPDATE coloringchess_scores SET wins = wins + 1 WHERE name = ?;
-- ... és ha nem volt ilyen játékos (0 sor változott), felvesszük 1 ponttal
INSERT INTO coloringchess_scores (name, wins) VALUES (?, 1);

-- toplista
SELECT name, wins
  FROM coloringchess_scores
 ORDER BY wins DESC, name ASC
 LIMIT ?;
```

**Miért `UPDATE`, és ha kell, `INSERT`?** Mert ez minden adatbázisban ugyanígy működik: az `executeUpdate()` visszaadja, hány sor változott, és ha 0, a játékos még nem szerepelt. Egy utasítással is megoldható („upsert”), de az adatbázisonként másképp írandó: SQLite-ban `INSERT ... ON CONFLICT (name) DO UPDATE SET wins = wins + 1`, MySQL-ben `INSERT ... ON DUPLICATE KEY UPDATE wins = wins + 1`. A `wins = wins + 1` az adatbázisban számol, így a Java-oldalnak nem kell előbb kiolvasnia a régi értéket.

**Miért `UNIQUE COLLATE NOCASE`?** A `UNIQUE` miatt egy név csak egyszer szerepelhet; ha a program hibásan kétszer szúrná be, az adatbázis nem engedné. A `COLLATE NOCASE` miatt az „Anna” és az „anna” ugyanaz a játékos, a `WHERE name = ?` is így hasonlít. A MySQL alapértelmezett összehasonlítása ugyanígy nem különbözteti meg a kis- és nagybetűt, így a két adatbázis ugyanúgy viselkedik.

```mermaid
erDiagram
    COLORINGCHESS_SCORES {
        INTEGER id PK
        TEXT name UK
        INTEGER wins
    }
```

A feladat SQLite-ot vagy MySQL-t enged; ez a megoldás SQLite-ot használ. **MySQL-lel** csak a kapcsolódás és egy-két SQL-részlet más, a Java-kód többi része (a `PreparedStatement`-ek, a `ResultSet` feldolgozása, a backend, a nézet) ugyanaz:

| | MySQL | SQLite |
|---|---|---|
| URL | `jdbc:mysql://localhost:3306/progtech` | `jdbc:sqlite:coloringchess.db` |
| felhasználó, jelszó | kell (`progtech` / `progtech`) | nem kell |
| szerver / Docker | kell | nem kell, egyetlen fájl |
| tábla létrehozása | a program, `CREATE TABLE IF NOT EXISTS` (vagy kivételesen a `mysql-elokeszites.sql`) | a program, `CREATE TABLE IF NOT EXISTS` |
| automatikus azonosító | `id INT AUTO_INCREMENT PRIMARY KEY` | `id INTEGER PRIMARY KEY AUTOINCREMENT` |
| név szövegként | `name VARCHAR(30) NOT NULL UNIQUE` (kis- és nagybetű alapból egyforma) | `name TEXT NOT NULL UNIQUE COLLATE NOCASE` |
| szöveg hossza (a `CHECK`-ben) | `CHAR_LENGTH(name)` (a `LENGTH` bájtot számol) | `length(name)` |
| jogosultság (`mysql-elokeszites.sql`) | `SELECT, INSERT, UPDATE, CREATE`: az `UPDATE` a pontszám növeléséhez kell | nincs |
| meghajtó | `com.mysql:mysql-connector-j` | `org.xerial:sqlite-jdbc` (1 jar, nincs további függősége) |

### 5.1 Védelmek

Annyi, amennyi egy ilyen programban észszerű. Mindegyik egy-két sor.

| Mi ellen | Hogyan | Hol |
|---|---|---|
| A nézet közvetlenül az adatbázishoz nyúl | a nézet csak a backendet (`GameModel`) hívja, DTO-t kap és küld; a `view` csomag a `persistence`-t és a `java.sql`-t nem importálja, a `Leaderboard` és a `Board` csomagszintű | `GameWindow`, `ScoreDialog`, `GameModel` |
| A felület pontot ad, amikor nem kellene | a mentési kérés (`SaveScoreRequest`) csak a nevet hozza; a backend csak akkor ment, ha a játéknak van győztese, és csak egyszer | `GameModel.saveScore` |
| A nézet átírja a játék állását, vagy szabálytalanul lép | a nézet csak megváltoztathatatlan pillanatképet kap (`GameStateDto`, mély másolat); a lépés szabályosságát a modell ellenőrzi, a szabálytalan kattintás hatástalan | `GameModel.getState`, `GameModel.select`, `Board.move` |
| A játék nem érhet véget | a blokkolt mezők sorsolása után a szabad mezők összefüggők; a körbezárt bástya kimarad; a jeles szinten az idő is véget vet a játéknak | `Board.create`, `GameModel.select`, `GameModel.tick` |
| **SQL injection** | minden érték `PreparedStatement` `?` paraméterként megy (a `LIMIT` is), az SQL szövegébe soha nem fűzünk felhasználói adatot | `JdbcScoreRepository.addWin`, `findTop` |
| Hibás / furcsa név | **fehérlista:** 1–30 karakter, betű (ékezetes is), számjegy, szóköz, `. _ ' -`. A nézet levágja a szóközöket (`strip`), és amíg a név nem jó, újra kérdez | `Leaderboard.isValidName` (a nézetnek: `GameModel.isValidName`), `GameWindow.askName` |
| **Swing HTML-megjelenítés** | egy `<html>…` kezdetű név a `JTable` cellájában HTML-ként jelenne meg. A fehérlista nem enged `<`-t, így ez nem fordulhat elő | `Leaderboard` |
| Hibás sor, kétszer szereplő név az adatbázisban | `NOT NULL`, `UNIQUE` és `CHECK` megszorítások. Ha a Java oldali ellenőrzés elmaradna, az adatbázis akkor sem fogad el hibás sort | `CREATE TABLE` |
| Nyitva maradt erőforrások | minden művelet saját kapcsolatot nyit, és `try-with-resources` zárja a `Connection`-t, a `Statement`-et és a `ResultSet`-et is | `JdbcScoreRepository` |
| Elérhetetlen adatbázis | a tároló a `SQLException`-t `StorageException`-né csomagolja; a nézet hibaüzenetet mutat, a játék megy tovább | `JdbcScoreRepository`, `GameWindow`, `ScoreDialog` |

Az aposztróf (`O'Neil`) **szándékosan megengedett**: jól mutatja, hogy az injection ellen a `PreparedStatement` véd, nem a karakterek tiltása.

---

## 6. Esemény–eseménykezelő párosítások

| Esemény | Forrás | Kezelő | Tevékenység |
|---|---|---|---|
| Kattintás egy mezőre | `BoardView` gombja (`ActionEvent`) | lambda a `createButton`-ben: `model.select(row, col)` | szabályos lépésnél a bástya odalép, az út átszíneződik, a másik játékos következik (vagy kimarad); a modell a tábla megtelését is vizsgálja; a nézet a `gameChanged` értesítésre új `GameStateDto`-t kér, és abból frissít |
| Game ▸ New game ▸ 4x4 / 6x6 / 8x8 | `JMenuItem` (`ActionEvent`) | `GameWindow.startNewGame(size)` | óra leáll, új tábla új blokkolt mezőkkel, a gombrács újraépül, `pack()`, óra újraindul |
| Game ▸ High scores | `JMenuItem` | `GameWindow.showScores()` | az óra megáll, megnyílik a `ScoreDialog` (modális), bezárás után az óra megy tovább |
| Game ▸ Exit, az ablak bezárása | `JMenuItem`, `JFrame.EXIT_ON_CLOSE` | `System.exit(0)` | kilépés |
| Eltelt 1 másodperc | `javax.swing.Timer` (`ActionEvent`) | lambda: `model.tick()` | hátralévő idő−−, értesítés; ha 0, a játék véget ér |
| A modell megváltozott | `GameModel` → `GameListener.gameChanged()` | `GameWindow.gameChanged()` | a tábla (`BoardView.refresh()`), az állapotsor és a kimaradás üzenetének frissítése |
| Győzelem | `GameModel` → `GameListener.gameWon(winner, w, b)` | `GameWindow.gameWon(…)` → `invokeLater(handleWin)` | óra leáll, a győztes nevének bekérése, mentés a backenddel, új játék |
| Döntetlen | `GameModel` → `GameListener.gameDrawn(w, b)` | `GameWindow.gameDrawn(…)` → `invokeLater(endWithMessage)` | óra leáll, üzenet, új játék |
| Lejárt az idő | `GameModel` → `GameListener.timeUp()` | `GameWindow.timeUp()` → `invokeLater(endWithMessage)` | óra leáll, üzenet, új játék |
| Close gomb a toplistán | `JButton` | `dialog.dispose()` | a toplista bezárul |

---

## 7. A szintek

A feladat szintjei egymásra épülnek, és a megoldás is így készült: minden szint az előzőt bővíti. A `Szintek` mappában mindegyik állapot külön, önállóan futtatható projekt; a [`Szintek/README.md`](Szintek/README.md) részletesen leírja, mi kerül be az egyes szinteken.

| Szint | Mit tud | Osztályok |
|---|---|---|
| 2 – Elégséges | 8 × 8-as alapjáték: lépés, színezés, a játék vége, győztes vagy döntetlen, új játék | `ColoringChess`, `GameWindow` (a szabályok is itt) |
| 3 – Közepes | Model-View, három táblaméret, a bástyák képe | + `model`: `Board`, `BoardSize`, `CellState`, `GameListener`, `GameModel`, `Player`, `Position`; `view`: `GameWindow`, `BoardView` |
| 4 – Jó | a győztes pontszáma SQLite-ban, toplista felugró ablakban, DTO-határ | + `GameStateDto`, `Leaderboard`, `Score`, `ScoreDto`, `SaveScoreRequest`, `ScoreRepository`, `StorageException`, `persistence.JdbcScoreRepository`, `view.ScoreDialog` |
| 5 – Jeles | blokkolt mezők, kimaradás, egyperces játékidő Timerrel | `ColoringChess/` – ugyanazok az osztályok, bővítve |

---

## 8. Futtatás

**JDK 21 vagy újabb** kell. A nyelvi szint a minimum, Java 21 (`maven.compiler.release`); a projekt minden újabb JDK-n is fordul és fut. Régebbi JDK-val a `maven-enforcer-plugin` érthető hibaüzenettel állítja le a buildet. A fordító minden figyelmeztetést kér (`-Xlint:all`), és egyet sem ad.

Minden projekt (a `ColoringChess` és a `Szintek` alatti három is) sima Maven-projekt, ezért NetBeansben, IntelliJ IDEA-ban és VS Code-ban is ugyanúgy, beállítás nélkül megnyitható, Windowson, macOS-en és Linuxon is. Mindig **a projekt mappáját** nyisd meg (ahol a `pom.xml` van), ne a `SzinezosSakk` mappát.

**NetBeans:** *File ▸ Open Project* → a projekt mappája → *Run* (F6). Az `nbactions.xml` megmondja a főosztályt.

**IntelliJ IDEA:** *File ▸ Open* → a projekt mappája → *Trust Project*. A futtatási konfiguráció (**ColoringChess**) a `.run/` mappából magától megjelenik a felső eszköztáron, a *Run* (Shift+F10) ezt indítja. Ha az IntelliJ nem találja a JDK-t: *File ▸ Project Structure ▸ Project ▸ SDK* → egy 21-es vagy újabb JDK.

**VS Code:** *File ▸ Open Folder…* → a projekt mappája. Ha még nincs telepítve, a VS Code felajánlja az *Extension Pack for Java* bővítményt. A *Run ▸ Run Without Debugging* (Ctrl+F5) a `.vscode/launch.json` **ColoringChess** beállítását indítja.

**Natív hozzáférés:** az sqlite-jdbc natív könyvtárat tölt be, amit JDK 22-től engedélyezni kell (`--enable-native-access=ALL-UNNAMED`), különben a program figyelmeztetést ír ki. Ez minden indítási módhoz be van állítva: NetBeans (`nbactions.xml`), IntelliJ (`.run/ColoringChess.run.xml`), VS Code (`.vscode/launch.json`, `.vscode/settings.json`), `mvn exec:java` (`.mvn/jvm.config`), `java -jar` (`Enable-Native-Access` a jar manifestjében).

**Parancssor** (a projekt mappájából):

```bash
mvn compile exec:java          # futtatás
mvn package                    # target/coloringchess-1.0-SNAPSHOT.jar + target/lib/sqlite-jdbc-….jar
java -jar target/coloringchess-1.0-SNAPSHOT.jar
```
