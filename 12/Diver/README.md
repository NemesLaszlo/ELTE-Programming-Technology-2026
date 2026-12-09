# Gyöngyhalász (Diver) – minta beadandó a 3. feladatsorhoz

Ez a projekt a 3. beadandó **mintamegoldása**: nem a feladatlap egyik feladata (azok ki vannak osztva), hanem egy **hasonló szerkezetű saját játék**, ugyanazokkal a követelményekkel: elemi grafika, WASD, előre definiált pályák fájlokban, időzítő, életek, járőröző ellenfelek, a játék végén név és mentés adatbázisba, a 10 legjobb egy menüből, új játék egy másik menüből. A dokumentáció azt mutatja, mit kell egy beadandó leírásának tartalmaznia; a kód azt, hogyan érdemes felépíteni.

> **A beadandó dokumentációját DOCX vagy PDF formátumban kell leadni.** Ez a leírás csak azért Markdown, mert a repó a GitHubon így olvasható. A fejezetei (1–6.) azok, amiket a saját dokumentációtokba is bele kell tenni; a diagramokat bármilyen eszközzel elkészíthetitek, képként.

```
src/main/java/diver/            a program
src/main/resources/levels/      a 10 pálya (level01.txt ... level10.txt)
src/test/java/diver/            70 JUnit teszt
uml/                            a diagramok külön is (.mmd forrás, .svg, .png)
compose.yaml                    a MySQL-konténer leírása (opcionális)
```

## 1. A feladat

### 1.1 A feladat leírása

Egy búvár gyöngyöket gyűjt egy sziklás, víz alatti barlangban. A barlang egy rács, amelynek mezői szikla (nem járható) vagy víz; néhány vízmezőn gyöngy van. A búvár a hajónál (a pálya kezdőhelyén) indul, és a **W/A/S/D** billentyűkkel (vagy a nyilakkal) egy-egy mezőt lép a négy irányba; sziklára és a pályán kívülre nem léphet. Ha gyöngyös mezőre lép, felveszi a gyöngyöt: ez 1 pont.

A barlangban **cápák** járőröznek: mindegyik egy egyenes mentén, **vízszintesen vagy függőlegesen**, és ha sziklába vagy a pálya szélébe ütközik, megfordul. A cápa **látja** a saját mezőjét és az előtte lévő mezőt (az irányában, 1 egység távolságig), sziklán át nem. Ha a búvár egy cápa látóterébe kerül, **elveszít egy életet**, és visszakerül a hajóhoz. 3 élettel indul.

Ha a búvár a pálya **minden gyöngyét** összegyűjtötte, a következő pálya jön; **10 előre elkészített pálya** van, fájlokban, és mind végigjátszható. A 10. után újra az 1. következik, a pontszám és az életek megmaradnak. Az ablak mutatja a pálya sorszámát, a hátralévő gyöngyöket, az életeket, a pontszámot és a **játék kezdete óta eltelt időt**.

Ha elfogy a 3 élet, **vége a játéknak**: egy felugró ablak bekéri a játékos nevét, és a program az eredményt (a nevet és az összegyűjtött gyöngyök számát) **adatbázisba** menti. Egy menüpontból megtekinthető a **10 legjobb** eredmény a játékosok nevével és pontszámával; egy másik menüpontból bármikor **új játék** indítható.

### 1.2 Elemzés – a szabályok

| # | Szabály | Hol van megvalósítva |
| --- | --- | --- |
| 1 | A pálya rács; a mezők: szikla, víz, gyöngy; a kezdőhely és a cápák kezdőhelye a pályafájlban | `Tile`, `Level.parse` |
| 2 | A pálya fájlból jön; 10 pálya; a fájl szigorúan ellenőrizve (egyforma sorok, pontosan egy kezdőhely, van gyöngy, ismert jelek) | `Level.load`, `Level.parse` |
| 3 | Minden pálya végigjátszható: minden gyöngy elérhető a kezdőhelyről | `Level.isPlayable` (BFS), `LevelTest.allBuiltInLevelsLoadAndArePlayable` |
| 4 | A búvár egy mezőt lép a négy irányba; sziklára és a pályán kívülre nem | `Game.move` |
| 5 | Gyöngyre lépve felveszi: +1 pont, a mező víz lesz | `Game.move` |
| 6 | A cápa az irányába lép minden `SHARK_PERIOD`-ik ütemben; sziklánál és a szélen megfordul (és abban az ütemben nem lép) | `Shark.patrol`, `Game.tick` |
| 7 | A cápa látja a saját mezőjét és az előtte lévő `VISION` = 1 mezőt; sziklán át nem | `Shark.sees` |
| 8 | Ha a búvár egy cápa látóterében van (lépés vagy cápalépés után): -1 élet, vissza a kezdőhelyre | `Game.checkSharks` |
| 9 | 0 élet: vége; utána a `move` és a `tick` nem csinál semmit | `Game.move`, `Game.tick`, `Game.isOver` |
| 10 | Az utolsó gyöngy után a következő pálya; az utolsó után az első; a pont és az élet marad | `Game.move` → `startLevel` |
| 11 | Az idő a játék kezdetétől, ütemekben; a vége után nem nő | `Game.getElapsedMillis` |
| 12 | A játék végén név, mentés (a pontszámot a modell adja, egy játék egyszer menthető); a 10 legjobb; új játék | `DiverGUI.gameOver`, `Game.saveScore`, `Game.topScores`, `Game.newGame`, `Leaderboard`, `JdbcHighScoreRepository` |

Két dolgot érdemes külön eldönteni, mert a feladatlap nyitva hagyja:

- **Mi az "egység"?** A rács egy mezője. A cápa a saját mezőjét és az előtte lévő egyet látja (`Shark.VISION = 1`); ez egy konstans, nagyobb látótér egy szám átírása (a teszteknek is).
- **Mikor ellenőrizzük az elkapást?** Minden búvárlépés után és minden cápalépés után; a két esemény között nem történik semmi, így nincs más időpont, amikor változhatna. A kezdőhelyre visszakerült búvárt nem kapjuk el azonnal újra (a pályák úgy készülnek, hogy a kezdőhely cápától távol legyen; a `LevelTest` ellenőrzi, hogy induláskor egy cápa sem látja).

### 1.3 Felhasználói felület

```
┌ Diver ──────────────────────────────────────────────────────────────┐
│ Game                                                                │  ← menü: New game (Ctrl+N), High scores (Ctrl+H), Exit (Ctrl+Q)
├─────────────────────────────────────────────────────────────────────┤
│ Level: 1/10   Pearls left: 3   Lives: 3   Score: 1   Time: 0:12     │  ← állapotsor: a modellből frissül minden ütemben
├─────────────────────────────────────────────────────────────────────┤
│ ▓▓▓▓▓▓▓▓▓▓▓▓                                                        │
│ ▓☺ · · · · · · · · · ▓                                              │  ← a búvár (sárga kör)
│ ▓ · ▓▓▓ · ▓▓▓ · · ▓                                                 │  ← szikla: barna; víz: kék (sakktábla)
│ ▓ · ▓ ○ · · · · ○ ▓ · ▓                                             │  ← gyöngy: fehér kör
│ ▓ · ▓ · ▓▓▓▓ · ▓ · ▓                                                │
│ ▓ · ○ · · ►▒ · · · ○ · ▓                                            │  ← cápa: szürke háromszög az irányába;
│ ▓ · · · · · · · · · · ▓                                             │     a látótere halvány piros
│ ▓▓▓▓▓▓▓▓▓▓▓▓                                                        │
└─────────────────────────────────────────────────────────────────────┘
```

A játék végén két felugró ablak: a név bekérése (*Game over! You collected 7 pearls in 1:02. Your name:*), majd a ranglista (táblázat: #, Name, Pearls, Date). A *Game ▸ High scores* ugyanezt a táblázatot mutatja bármikor; közben a játék áll.

## 2. A program szerkezete

### 2.1 Rétegek: frontend és backend

A program három csomagból áll, és a függőségek egy irányba mutatnak: a nézet a backendet ismeri, a backend a nézetet nem; a tárolás a backend interfészét valósítja meg.

A backend a nézet felé **egyetlen objektum: a `Game`**. Úgy viselkedik, mint egy termék API-ja: a nézet **parancsokat** küld egyszerű értékekkel (`move(Direction)`, `tick()`, `newGame()`), egy **kérést** a mentéshez (`saveScore(SaveScoreRequest)`), és **csak DTO-kat** kap vissza: az állapotot változhatatlan pillanatképként (`getState()` → `GameStateDto`), a ranglistát `HighScoreDto`-kként (`topScores()`; a lista hosszát, 10-et, a backend szabja meg: `Leaderboard.TOP_LIMIT`). A ranglista backendjét (`Leaderboard`) a `Game` hozza létre és tartja magánál; a `Leaderboard` csomagszintű, a nézet nem is látja. A belső objektumokat (`Level`, `Shark`, a `tiles` tömb, `HighScore`) a nézet nem kapja meg. **Minimális publikus API:** csak az publikus, amire a nézetnek tényleg szüksége van (a `Game(repository)` konstruktor, a parancsok, `getState`, `saveScore`, `topScores`, `isValidName`, `MAX_NAME_LENGTH` és a változtathatatlan beállítások: `TICK_MS`, `SHARK_PERIOD`, `LIVES`); minden más csomagszintű, így később szabadon átírható. A DTO-kban szereplő értéktípusok (`Direction`, `Tile`, a változtathatatlan `Position` rekord) publikusak: egy változtathatatlan értéktípus nyugodtan része lehet az API szerződésének (a viselkedésük – `step`, `opposite`, `isPassable` – viszont csomagszintű, mert az már szabály). Ha a felületet lecseréljük (konzol, web), a játék szabályai és a ranglista kezelése együtt maradnak a backendben, és az új felület ugyanezt a néhány metódust hívja.

```mermaid
flowchart LR
    subgraph nezet [nézet – Swing: parancsot küld, DTO-t kap]
        GUI[DiverGUI<br>ablak, menü, állapotsor, Timer]
        Panel[GamePanel<br>paintComponent, key binding]
        Dialog[HighScoresDialog<br>JTable]
    end
    subgraph backend [backend – modell: nincs Swing]
        Game[Game<br>a nézet EGYETLEN backend-objektuma<br>move, tick, newGame, getState<br>saveScore, topScores, isValidName]
        Dto[/DTO-k a határon<br>be: SaveScoreRequest<br>ki: GameStateDto, HighScoreDto/]
        Level[Level<br>pálya fájlból, isPlayable]
        Shark[Shark<br>patrol, sees, visibleCells]
        Board[Leaderboard – csomagszintű<br>save, top → HighScoreDto<br>modell: HighScore]
        Repo[/HighScoreRepository<br>interfész/]
    end
    subgraph db [tárolás – JDBC: az egyetlen hely, ahol SQL van]
        Jdbc[JdbcHighScoreRepository<br>CREATE TABLE, INSERT, SELECT]
        Database[Database<br>URL, user, password]
    end
    GUI -->|"tick, newGame, getState<br>saveScore(SaveScoreRequest), topScores"| Game
    Panel -->|"move(Direction), getState"| Game
    GUI -->|List of HighScoreDto| Dialog
    Game -.-> Dto
    Game --> Level
    Game --> Shark
    Game -->|"létrehozza és tartja"| Board
    Board --> Repo
    Jdbc -.->|megvalósítja| Repo
    Jdbc --> Database
    Database -->|jdbc:sqlite / jdbc:mysql| DB[(diver.db<br>vagy MySQL)]
    Level -->|getResourceAsStream| Files[/levels/level01..10.txt/]
```

| Réteg | Csomag | Mit tud | Mit nem tud |
| --- | --- | --- | --- |
| **nézet** (frontend) | `diver.view` | rajzol, billentyűt és menüt kezel; a `Game`-nek parancsot és `SaveScoreRequest`-et küld; csak DTO-kból (`GameStateDto`, `HighScoreDto`) rajzol és ír | a szabályokat (a cápa látóterét is a backend számolja); a `Game` belsejét (`Level`, `Shark`); hogy van ranglista-backend (`Leaderboard`) és hogy hol tárolódik (a `db` csomagot és a `java.sql`-t nem importálja) |
| **backend** (modell) | `diver.model` | a játék szabályai (`Game`, `Level`, `Shark`), a ranglista szabályai (`Leaderboard`, a `Game` része), a ranglista modellje (`HighScore`), a határon átmenő DTO-k (`GameStateDto`, `HighScoreDto`, `SaveScoreRequest`), a tárolás elvárt felülete (`HighScoreRepository`) | hogy Swing vagy konzol a felület; hogy SQLite vagy MySQL a tároló; nincs benne `javax.swing`, `java.awt`, `java.sql` |
| **tárolás** | `diver.db` | SQL, JDBC, a kapcsolat adatai | a játékot; a felületet |

A rétegeket a `main` (`Diver`) köti össze: `new DiverGUI(new Game(new JdbcHighScoreRepository()))`. A nézet egyetlen backend-objektumot kap; a `Game` a tárolóból maga készíti el a `Leaderboard`-ot.

### 2.2 Fájlok

```
src/main/java/diver/
├── Diver.java                      belépési pont: összeköti a rétegeket
├── model/                          BACKEND – nincs benne Swing, AWT, SQL
│   ├── Direction.java              a négy irány (publikus értéktípus; dRow, dCol, opposite csomagszintű)
│   ├── Position.java               sor, oszlop (publikus rekord; step(Direction) csomagszintű)
│   ├── Tile.java                   ROCK, WATER, PEARL
│   ├── Level.java                  egy pálya kiinduló állapota (csomagszintű): parse, load, isPlayable
│   ├── Shark.java                  egy cápa (csomagszintű): patrol, sees, visibleCells
│   ├── Game.java                   a nézet egyetlen backend-objektuma: move, tick, newGame, getState; saveScore, topScores
│   ├── GameStateDto.java           a DTO: az állapot változhatatlan pillanatképe a nézetnek (rekord, benne SharkDto)
│   ├── SaveScoreRequest.java       a kérés: a nézet ezzel kéri a mentést, csak a névvel (rekord)
│   ├── Leaderboard.java            a ranglista backendje (csomagszintű, a Game tartja): save, top; név-ellenőrzés; modell -> DTO
│   ├── HighScore.java              a modell: egy eredmény, ahogy a backend és a tároló kezeli (rekord)
│   ├── HighScoreDto.java           a DTO: egy sor, ahogy a nézet kapja, a helyezéssel (rekord)
│   ├── HighScoreRepository.java    interfész: amit a backend a tárolástól elvár
│   └── StorageException.java       a tárolás hibája
├── db/                             TÁROLÁS
│   ├── Database.java               a kapcsolat adatai: SQLite (alap) / MySQL (kikommentezve)
│   └── JdbcHighScoreRepository.java  a HighScoreRepository JDBC-vel; code-first; PreparedStatement
└── view/                           NÉZET – Swing
    ├── GamePanel.java              paintComponent: a pálya rajzolása a GameStateDto-ból; key binding: WASD → Game.move
    ├── HighScoresDialog.java       a ranglista táblázata (JTable) DTO-kból
    └── DiverGUI.java               az ablak, a menü, az állapotsor, a Timer; a játék vége
src/main/resources/levels/level01.txt ... level10.txt
src/test/java/diver/
├── model/LevelTest.java            12 teszt: a pálya beolvasása, ellenőrzése, a 10 pálya
├── model/GameTest.java             38 teszt: a játék szabályai kis pályákon; mentés, ranglista, new game, pillanatkép
├── model/LeaderboardTest.java      11 teszt: a ranglista backendje memóriabeli tárolóval
├── model/InMemoryHighScoreRepository.java  memóriabeli tároló a GameTest-nek és a LeaderboardTest-nek
└── db/JdbcHighScoreRepositoryTest.java  9 teszt: a tároló ideiglenes SQLite-fájlon
```

### 2.3 UML osztálydiagram

```mermaid
classDiagram
    direction TB

    namespace modell_jatek {
        class Direction {
            <<enumeration>>
            UP
            DOWN
            LEFT
            RIGHT
            ~getDRow() int
            ~getDCol() int
            ~opposite() Direction
        }
        class Position {
            <<record>>
            +row : int
            +col : int
            ~step(Direction) Position
        }
        class Tile {
            <<enumeration>>
            ROCK
            WATER
            PEARL
            ~isPassable() boolean
        }
        class Level {
            <<csomagszintű>>
            ~LEVEL_COUNT : int$
            -tiles : Tile[][]
            -start : Position
            -sharks : List~Shark~
            ~load(int number)$ Level
            ~loadAll()$ List~Level~
            ~parse(List~String~ lines)$ Level
            ~isPlayable() boolean
            ~copyTiles() Tile[][]
            ~newSharks() List~Shark~
            ~contains(Position) boolean
            ~getTile(Position) Tile
            ~getStart() Position
            ~getPearlCount() int
        }
        class Shark {
            <<csomagszintű>>
            ~VISION : int$
            -position : Position
            -direction : Direction
            ~patrol(Level)
            ~sees(Position, Level) boolean
            ~visibleCells(Level) List~Position~
        }
        class Game {
            +TICK_MS, SHARK_PERIOD, LIVES, MAX_NAME_LENGTH : int$
            -leaderboard : Leaderboard
            -levels : List~Level~
            -levelIndex : int
            -tiles : Tile[][]
            -diver : Position
            -sharks : List~Shark~
            -pearlsLeft, lives, score : int
            -ticks : long
            -over, scoreSaved : boolean
            +Game(HighScoreRepository)
            ~Game(HighScoreRepository, List~Level~)
            +newGame()
            +move(Direction) boolean
            +tick()
            +getState() GameStateDto
            +saveScore(SaveScoreRequest)
            +topScores() List~HighScoreDto~
            +isValidName(String)$ boolean
            -checkSharks()
            -startLevel(int)
            ~getTile(Position) Tile
            ~getDiver() Position
            ~getSharks() List~Shark~
            ~getScore() int
            ~isOver() boolean
        }
    }

    namespace dto_hatar {
        class GameStateDto {
            <<record>>
            +tiles : List~List~Tile~~
            +diver : Position
            +sharks : List~SharkDto~
            +levelNumber, levelCount, pearlsLeft : int
            +lives, score : int
            +elapsedMillis : long
            +over : boolean
            +rows() int
            +cols() int
            +tileAt(Position) Tile
        }
        class SharkDto {
            <<record>>
            +position : Position
            +direction : Direction
            +vision : List~Position~
        }
        class SaveScoreRequest {
            <<record>>
            +name : String
        }
        class HighScoreDto {
            <<record>>
            +rank : int
            +name : String
            +score : int
            +createdAt : LocalDateTime
        }
    }

    namespace modell_ranglista {
        class Leaderboard {
            <<csomagszintű>>
            ~MAX_NAME_LENGTH, TOP_LIMIT : int$
            -repository : HighScoreRepository
            ~save(String name, int score)
            ~top(int limit) List~HighScoreDto~
            ~clear()
            ~toDto(int rank, HighScore)$ HighScoreDto
            ~isValidName(String)$ boolean
        }
        class HighScoreRepository {
            <<interface>>
            +save(HighScore)
            +findTop(int limit) List~HighScore~
            +deleteAll()
        }
        class HighScore {
            <<record>>
            +name : String
            +score : int
            +createdAt : LocalDateTime
        }
        class StorageException {
            <<exception>>
        }
    }

    namespace tarolas {
        class JdbcHighScoreRepository {
            -url, user, password : String
            -tableChecked : boolean
            +save(HighScore)
            +findTop(int limit) List~HighScore~
            +deleteAll()
            -connect() Connection
        }
        class Database {
            +URL, USER, PASSWORD : String$
            +connect()$ Connection
        }
    }

    namespace nezet {
        class DiverGUI {
            -frame : JFrame
            -gamePanel : GamePanel
            -timer : Timer
            -game : Game
            -tick()
            -refreshStatus(GameStateDto)
            -gameOver(GameStateDto)
            -askName(int score) String
            -showHighScores()
            -newGame()
        }
        class GamePanel {
            +CELL : int$
            -game : Game
            +updatePreferredSize()
            +paintComponent(Graphics)
            -bindKeys()
            -drawTile(Graphics2D, Position, Tile)
            -drawVision(Graphics2D, SharkDto)
            -drawShark(Graphics2D, SharkDto)
            -drawDiver(Graphics2D, Position)
        }
        class HighScoresDialog {
            +HighScoresDialog(Frame, List~HighScoreDto~)
        }
    }

    class Diver {
        +main(String[] args)$
    }

    Game "1" o-- "1..*" Level : levels
    Game "1" *-- "*" Shark : sharks
    Level "1" *-- "*" Shark : kezdőhelyek
    Game ..> Position
    Game ..> Tile
    Game ..> Direction
    Shark --> Position
    Shark --> Direction
    Level ..> Position
    Level ..> Tile
    Position ..> Direction

    Game "1" *-- "1" Leaderboard : létrehozza, tartja
    Game ..> GameStateDto : getState, kifelé
    Game ..> SaveScoreRequest : saveScore, befelé
    Game ..> HighScoreDto : topScores, kifelé
    Game ..> HighScoreRepository : a konstruktor kapja
    GameStateDto "1" *-- "*" SharkDto
    GameStateDto ..> Position
    GameStateDto ..> Tile
    SharkDto ..> Direction
    Leaderboard "1" --> "1" HighScoreRepository : tároló
    Leaderboard ..> HighScore : modell, befelé
    Leaderboard ..> HighScoreDto : DTO, kifelé
    Leaderboard ..> StorageException
    HighScoreRepository ..> HighScore
    HighScoreRepository ..> StorageException
    HighScoreRepository <|.. JdbcHighScoreRepository
    JdbcHighScoreRepository ..> Database : URL, USER, PASSWORD

    Diver ..> DiverGUI : létrehozza
    Diver ..> Game : létrehozza
    Diver ..> JdbcHighScoreRepository : létrehozza
    DiverGUI "1" --> "1" Game : parancsok, getState, saveScore, topScores
    DiverGUI "1" *-- "1" GamePanel
    DiverGUI ..> GameStateDto : állapotsor
    DiverGUI ..> SaveScoreRequest : létrehozza
    DiverGUI ..> HighScoresDialog : létrehozza
    DiverGUI ..> StorageException : elkapja
    GamePanel --> Game : move, getState
    GamePanel ..> GameStateDto : rajzolja
    HighScoresDialog ..> HighScoreDto : megjeleníti
```

A diagram forrása és képként: [`uml/2-osztalydiagram.mmd`](uml/2-osztalydiagram.mmd), [`.svg`](uml/2-osztalydiagram.svg), [`.png`](uml/2-osztalydiagram.png). A mintában Mermaid-szöveggel készült, de ez nem követelmény: a saját dokumentációba bármilyen eszközzel rajzolt osztálydiagram jó, képként beillesztve.

### 2.4 Az osztályok és a metódusok

#### `Direction` (enum), `Position` (record), `Tile` (enum)

A rács alapfogalmai. A `Direction` az elmozdulást adja (`dRow`, `dCol`) és az ellentétét (`opposite`, a cápa fordulásához); a `Position.step(direction)` a szomszédos mező; a `Tile.isPassable()` mondja meg, rá lehet-e lépni (csak a szikla nem). Maguk a típusok publikusak, mert a nézet parancsában (`move(Direction)`) és a pillanatképben (`GameStateDto`) is szerepelnek: változtathatatlan értéktípusok, ezért nyugodtan részei lehetnek az API szerződésének. Ezek a metódusok viszont a mozgás szabályai, ezért csomagszintűek: a nézet nem használja őket.

#### `Level` – egy pálya kiinduló állapota

Csomagszintű osztály (minden metódusával): a backend belső része, a nézet a pályát a `GameStateDto`-ból rajzolja.

| Művelet | Mit csinál |
| --- | --- |
| `load(number)`, `loadAll()` | a beépített pályák az `src/main/resources/levels` mappából (a jar belsejéből, `getResourceAsStream`) |
| `parse(lines)` | pálya a szöveges sorokból; a `D`, `H`, `V` jelekből a kezdőhely és a cápák, alattuk víz; **szigorú**: egyforma sorhossz, pontosan egy `D`, legalább egy `P`, ismert jelek; a hibaüzenet megmondja a sort |
| `isPlayable()` | minden gyöngy elérhető-e a kezdőhelyről (szélességi bejárás, ld. 3.1) |
| `copyTiles()`, `newSharks()` | a `Game` ezekkel kap **saját másolatot**: a `Level` nem változik a játék közben, ezért akárhányszor újrakezdhető |
| `contains`, `getTile`, `getStart`, `getSharks`, `getPearlCount`, `getRows`, `getCols` | lekérdezések |

#### `Shark` – egy cápa

| Művelet | Mit csinál |
| --- | --- |
| `patrol(level)` | egy lépés az irányba, ha a következő mező szabad; különben megfordul, és nem lép (csomagszintű: csak a `Game` hívja) |
| `visibleCells(level)` | az előtte lévő legfeljebb `VISION` mező az irányában; szikla és a pálya széle megállítja. A `sees` és a `GameStateDto` (a nézet rajza) is ezt használja: a szabály egy helyen van |
| `sees(target, level)` | a saját mezője, vagy benne van a `visibleCells`-ben |

Maga az osztály is csomagszintű: a cápa a backend belső, változtatható entitása; a nézet a `GameStateDto.SharkDto` pillanatképet kapja róla.

#### `Game` – a játék

| Művelet / lekérdezés | Mit csinál |
| --- | --- |
| `Game(repository)`, `Game(repository, levels)` | új játék a 10 beépített pályával, vagy tetszőleges pályákkal (a tesztek kis, szövegként megadott pályákat adnak; ez a konstruktor csomagszintű, mint a `Level`); a ranglista tárolóját is kapja, és ebből létrehozza a saját `Leaderboard`-ját |
| `newGame()` | ugyanez a `Game` elölről: 1. pálya, teli élet, 0 pont, 0 idő, újra menthető eredmény. A nézet nem hoz létre új `Game`-et: egy példány kíséri végig a programot |
| `move(direction)` | a búvár lépése: szikla / szél → nem történik semmi (`false`); gyöngy → +1 pont; utolsó gyöngy → következő pálya; különben elkapás-ellenőrzés |
| `tick()` | egy ütem: az idő telik; minden `SHARK_PERIOD`-ik ütemben a cápák lépnek, majd elkapás-ellenőrzés |
| `checkSharks()` (privát) | ha valamelyik cápa látja a búvárt: -1 élet, vissza a kezdőhelyre; 0 élet → vége |
| `getState()` | az állapot **pillanatképe** a nézetnek (`GameStateDto`): a mezők, a búvár, a cápák a látóterükkel, a pálya sorszáma, a gyöngyök, az életek, a pont, az idő, vége-e. Másolat, nem módosítható |
| `saveScore(request)` | a befejezett játék eredménye a ranglistára, a `SaveScoreRequest` nevével; **a pontszámot a `Game` a saját állapotából veszi**. Az ellenőrzés sorrendje, mint egy éles API-ban: **előbb a kérés** (`null` kérés vagy rossz név → `IllegalArgumentException`, mint HTTP-ben a 400), **utána az állapot** (a játéknak még nincs vége, vagy már elmentették → `IllegalStateException`, mint a 409); rossz névre tehát akkor is `IllegalArgumentException` jön, ha a játék még tart. `StorageException`: nem sikerült tárolni; a `scoreSaved` csak sikeres tárolás után lesz igaz, ezért újra próbálható |
| `topScores()` | a legjobb `Leaderboard.TOP_LIMIT` (10) eredmény `HighScoreDto`-kként, helyezéssel. Nincs paramétere: a lista hosszát a backend szabja meg (mint egy szerveren a lapméretet), a kliens nem kérhet tetszőleges hosszú listát |
| `isValidName(name)`, `MAX_NAME_LENGTH` | a név szabálya a nézetnek (a `Leaderboard`-é, a `Game` csak továbbadja, hogy a nézet ne ismerje a `Leaderboard`-ot) |
| `getTile(position)`, `getDiver()`, `getSharks()`, `getLevelNumber()`, `getLevelCount()`, `getPearlsLeft()`, `getLives()`, `getScore()`, `getElapsedMillis()`, `isOver()` | csomagszintű lekérdezések a teszteknek; a nézet nem látja őket, a `getState`-et használja |

#### `GameStateDto`, `SaveScoreRequest`, `Leaderboard`, `HighScore`, `HighScoreDto`, `HighScoreRepository`, `StorageException` – a határ és a ranglista backendje

| Osztály | Feladat |
| --- | --- |
| `GameStateDto` | a **DTO** a játék állapotáról (rekord): `tiles` (`List<List<Tile>>`), `diver`, `sharks` (`SharkDto`: hely, irány, látótér), `levelNumber`, `levelCount`, `pearlsLeft`, `lives`, `score`, `elapsedMillis`, `over`; kényelmi metódusok: `rows()`, `cols()`, `tileAt(position)`. A kompakt konstruktor mély, nem módosítható másolatot készít. A `Position` rekord, a `Tile` és a `Direction` enum: változhatatlan értékek, ezért lehetnek a DTO részei |
| `SaveScoreRequest` | a **kérés** (rekord, `name`): a nézet ezzel kéri a mentést. A pontszám szándékosan nincs benne: azt a backend tudja |
| `Leaderboard` | **csomagszintű**, a `Game` hozza létre és tartja. `save(name, score)`: a név ellenőrzése (`isValidName`: szóközök nélkül 1..50 karakter), a modell elkészítése a mostani idővel, mentés a tárolóba; `top(limit)`: a legjobbak a tárolóból, **modellből DTO-vá alakítva** (`toDto`), a helyezéssel; `TOP_LIMIT` = 10: ennyit kér a `Game.topScores` |
| `HighScore` | a **modell**: rekord (`name`, `score`, `createdAt`), a tábla egy sora; a backend és a tároló dolgozik vele, a nézet nem látja |
| `HighScoreDto` | a **DTO**: rekord (`rank`, `name`, `score`, `createdAt`); amit a nézet kap, a megjelenítéshez szükséges adatokkal (a helyezést a modell nem tárolja, a backend számolja) |
| `HighScoreRepository` | interfész: `save(HighScore)`, `findTop(limit)`, `deleteAll()`; a backend ezen keresztül tárol, és nem tudja, mi van mögötte |
| `StorageException` | ellenőrzött kivétel: a tárolás nem sikerült; a nézet ezt kapja el |

#### `JdbcHighScoreRepository`, `Database` – a tárolás

A `HighScoreRepository` megvalósítása JDBC-vel: **az egyetlen osztály, amiben SQL van.** Code-first (`CREATE TABLE IF NOT EXISTS` az első kapcsolatnál), minden művelet saját kapcsolattal (try-with-resources), minden érték `PreparedStatement` `?`-ével, a `SQLException` `StorageException`-né csomagolva. A tábla neve **`diver_highscores`**: több alkalmazás ugyanazt az adatbázist használja (MySQL-ben mind a `progtech`-et), ezért közös adatbázisban minden alkalmazás egyedi, előtaggal ellátott táblanevet kap (éles gyakorlat; a 10. heti HighScores példa még `highscores`-t használ, ott csak egy alkalmazás volt). A `Database` a kapcsolat adatai: SQLite alapból (`diver.db` a projekt mappájában), a MySQL-sorok kikommentezve (a 10. heti README írja le a Docker-konténert).

#### `DiverGUI`, `GamePanel`, `HighScoresDialog` – a nézet

| Osztály | Feladat |
| --- | --- |
| `DiverGUI` | az ablak, a menü, az állapotsor, a `Timer` (`TICK_MS` = 50 ms): minden ütemben `game.tick()`, majd `game.getState()`, `repaint`, állapotsor a pillanatképből; pályaváltáskor `pack()`; a játék végén `gameOver()`: név, `game.saveScore(new SaveScoreRequest(name))`, `game.topScores()`, `game.newGame()` |
| `GamePanel` | `paintComponent`: a `game.getState()` pillanatképből, mezőnként `CELL` × `CELL` képpont; szikla, víz, gyöngy, a cápák (háromszög az irányukba, a látóterük – `SharkDto.vision` – halvány piros), a búvár; **key binding** W/A/S/D (és a nyilak) → `game.move(direction)` |
| `HighScoresDialog` | modális ablak egy `JTable`-lel a DTO-kból; nem tud az adatbázisról |

### 2.5 Tervezési döntések

- **A `Level` változatlan, a `Game` másolaton dolgozik.** A felvett gyöngy a `Game` saját `tiles` tömbjében lesz víz, a `Level`-ben marad; a cápákból is új példányok készülnek. Így ugyanaz a `Level` újra és újra indítható, és a 10 pálya egyszer töltődik be.
- **A búvár mezőnként lép, a cápák ütemre.** A búvár lépése a billentyű lenyomása (`move`), a cápáké az idő (`tick`, minden tizedik ütemben). A kettő a modellben találkozik: mindkettő után `checkSharks`.
- **Az idő ütemekben.** `getElapsedMillis() = ticks × TICK_MS`: a tesztben "eltelik" az idő, ha hívjuk a `tick`-et; a modális ablakok alatt (a `Timer` áll) az idő is áll.
- **A látótér konstans** (`Shark.VISION`), és a nézet ki is rajzolja: a játékos látja, hova nem szabad lépni. A látott mezőket a backend számolja (`Shark.visibleCells`) és a `GameStateDto`-ban adja át; a nézet csak kirajzolja, így a szabály egyetlen helyen van, és a rajz nem térhet el attól, amivel a cápa elkap.
- **A nézet egyetlen backend-objektumot ismer: a `Game`-et.** A ranglistát is a `Game`-en át éri el (`saveScore`, `topScores`, `isValidName`); a `Leaderboard` csomagszintű, a `view` csomagból nem is látható. A felület így cserélhető: a játék és a ranglista kezelése együtt marad a backendben.
- **Be parancs, ki DTO (mint egy termék API-ja).** A nézet parancsokat küld (`move`, `tick`, `newGame`) és kérést (`SaveScoreRequest`), és csak DTO-kat kap (`GameStateDto`, `HighScoreDto`). A belső entitások (`Level`, `Shark`) és a `Game` lekérdező getterei csomagszintűek: a fordító akadályozza meg, hogy a nézet hozzájuk nyúljon (a `HighScore` modell a `db` csomag miatt publikus, de a nézet nem kapja meg). **Minimális publikus API:** ami nem kell a nézetnek, az nem publikus; ami nem publikus, azt később szabadon átírhatjuk.
- **A szabály a backendben.** A ranglista hossza (`Leaderboard.TOP_LIMIT`) a backendé, a `topScores()`-nak nincs paramétere (mint egy szerveren a lapméret); a `saveScore` előbb a kérést ellenőrzi (`IllegalArgumentException`, mint a 400), utána az állapotot (`IllegalStateException`, mint a 409).
- **Változhatatlan pillanatkép.** A `GameStateDto` mély másolat, a listái nem módosíthatók: a nézet nem tudja elrontani a játék állapotát, és egy kiadott pillanatkép nem változik meg, ha a játék közben továbblép. A nézet minden rajzoláskor újat kér (egy kis pályán ez néhány száz hivatkozás másolása, ütemenként: elhanyagolható).
- **A pontszámot a backend menti.** A `SaveScoreRequest`-ben csak a név van; a `Game` a saját, befejezett játékának pontszámát menti, és egy játékot csak egyszer (`scoreSaved`, a `newGame` törli). Így a felület nem tud rossz pontszámot vagy kétszer menteni.
- **Egy `Game` a program végéig.** Új játéknál a `newGame()` állítja vissza az állapotot; a nézet (és a `GamePanel`) végig ugyanazt a példányt tartja, nincs `setGame`.
- **A nézet nem függ a tárolástól.** A `view` csomag a `db` csomagot és a `java.sql`-t nem importálja; a `StorageException` a `model` csomagban van.
- **A tároló interfész.** A `Game` és a `Leaderboard` adatbázis nélkül tesztelhető (`GameTest`, `LeaderboardTest` memóriabeli tárolóval: `InMemoryHighScoreRepository`); a SQLite/MySQL csere csak a `Database` három sora.
- **A véletlen nincs a játékban.** A pályák előre adottak, a cápák determinisztikusan járőröznek: a játék teljesen kiszámítható, ezért minden teszt pontos állapotot vár. (A feladatlap más feladatainál – véletlen pálya, véletlen irányt választó sárkány – a `Random`-ot a konstruktor kapja, rögzített maggal tesztelve, mint a 8. heti Color clickerben.)

## 3. Implementáció – az érdekesebb részek

### 3.1 A pálya betöltése és a végigjátszhatóság ellenőrzése

A pálya egy szöveges rács az `src/main/resources/levels/levelNN.txt` fájlokban:

```
############
#D.........#
#.###.###..#
#.#P....P#.#
#.#.####.#.#
#.P..H...P.#
#..........#
############
```

| Jel | Jelentése |
| --- | --- |
| `#` | szikla |
| `.` | víz |
| `P` | gyöngy |
| `D` | a búvár kezdőhelye (a hajó); alatta víz |
| `H` | vízszintesen járőröző cápa, jobbra indul; alatta víz |
| `V` | függőlegesen járőröző cápa, lefelé indul; alatta víz |

A fájlokat a Maven a jar-ba csomagolja, és a program a `getResourceAsStream("/levels/level01.txt")` hívással olvassa: így bárhonnan indítva megtalálja őket (nem a munkakönyvtártól függ, mint az Arkanoid `data/` mappája). A `Level.parse` soronként és karakterenként megy végig a szövegen, és **minden hibát azonnal, a sor számával jelez**: nem egyforma sorhossz, ismeretlen jel, hiányzó vagy több kezdőhely, nincs gyöngy. Egy rossz pályafájl így a fejlesztés közben derül ki, nem a játékos gépén.

A feladatlap előírja, hogy minden pálya végigjátszható legyen. Ezt nem "ránézésre" tudjuk, hanem a program ellenőrzi: a `Level.isPlayable()` a kezdőhelyről **szélességi bejárással** (BFS) végigjárja a sziklán át nem vezető utakat, és megnézi, hogy minden gyöngy a bejárt mezők között van-e.

```java
public boolean isPlayable() {
    Set<Position> visited = new HashSet<>();
    Queue<Position> queue = new ArrayDeque<>();
    queue.add(start);
    visited.add(start);
    while (!queue.isEmpty()) {
        Position current = queue.remove();
        for (Direction direction : Direction.values()) {
            Position next = current.step(direction);
            if (contains(next) && getTile(next).isPassable() && visited.add(next)) {
                queue.add(next);
            }
        }
    }
    // minden gyöngy a visited halmazban van?
    ...
}
```

A `LevelTest.allBuiltInLevelsLoadAndArePlayable` tesztje mind a 10 pályát betölti, és ellenőrzi, hogy van gyöngy, van cápa, végigjátszható, és induláskor egy cápa sem látja a kezdőhelyet. Ha valaki elront egy pályafájlt, a teszt szól.

### 3.2 A cápák: járőrözés és látótér

A cápa állapota két adat: a helye és az iránya. A járőrözés egy lépés, és a fordulás egy ütemet "elvesz": a cápa a falnál megáll, megfordul, és a következő ütemben indul vissza. Ez egyszerű, és a játékosnak is látszik.

```java
void patrol(Level level) {
    Position next = position.step(direction);
    if (level.contains(next) && level.getTile(next).isPassable()) {
        position = next;
    } else {
        direction = direction.opposite();
    }
}
```

A látótér: a cápa a saját mezőjét látja, és előre `VISION` mezőt az irányában; sziklánál és a pálya szélénél a nézés megáll. A látott mezőket a `visibleCells` számolja mezőnként haladó ciklussal (ezért a `VISION` értéke szabadon növelhető), a `sees` erre épül. Ugyanezt a listát kapja a nézet is a `GameStateDto`-ban (`SharkDto.vision`), hogy halvány pirossal kirajzolja: a szabály egyetlen helyen van.

```java
List<Position> visibleCells(Level level) {
    List<Position> cells = new ArrayList<>();
    Position ahead = position;
    for (int distance = 1; distance <= VISION; distance++) {
        ahead = ahead.step(direction);
        if (!level.contains(ahead) || !level.getTile(ahead).isPassable()) {
            break;                        // szikla vagy a pálya széle: nem lát tovább
        }
        cells.add(ahead);
    }
    return cells;
}

boolean sees(Position target, Level level) {
    return position.equals(target) || visibleCells(level).contains(target);
}
```

A cápák átúsznak a gyöngyök fölött (a gyöngy marad), és egymáson is: két cápa egy mezőn nem hiba.

### 3.3 Ütemezés: lépés, ütem, idő

A játéknak két "órája" van. A **búvár** akkor lép, amikor a játékos billentyűt nyom (`move`): ez nem függ az időtől. A **cápák** az időre lépnek: a nézet `Timer`-e `TICK_MS` = 50 ms-onként hívja a `tick`-et, és minden `SHARK_PERIOD` = 10. ütemben (fél másodpercenként) a cápák egyet lépnek. Mindkét lépés után a `checkSharks` nézi meg, hogy a búvár veszélyben van-e.

Az eltelt idő `ticks × TICK_MS`: nem a rendszeróra, hanem az ütemek száma. Ezért a tesztben az idő "múlik", ha hívjuk a `tick`-et; a játék vége után nem nő; és amíg egy modális ablak nyitva van (a `Timer` áll), az idő is áll.

### 3.4 A ranglista: backend, DTO, tároló

A játék végén a nézet a `game.saveScore(new SaveScoreRequest(name))`-t hívja, a menüből a `game.topScores()`-t (a lista hossza a backend szabálya: `TOP_LIMIT` = 10), és `HighScoreDto`-kat kap. A `Game` előbb a kérést ellenőrzi (nem `null`, jó a név), utána azt, hogy vége van-e a játéknak és nincs-e már elmentve, majd a **saját pontszámával** a belső `Leaderboard`-nak adja tovább. A `Leaderboard` a nevet ellenőrzi, a modellt (`HighScore`) a mostani idővel állítja össze, és a `HighScoreRepository` interfészen át tárolja; a lekérdezett modellekből a nézetnek DTO-t készít a helyezéssel (`toDto`). A programban a tárolót a `JdbcHighScoreRepository` valósítja meg:

```sql
CREATE TABLE IF NOT EXISTS diver_highscores (
    name       VARCHAR(50) NOT NULL,
    score      INTEGER     NOT NULL,
    created_at TIMESTAMP   NOT NULL
);
INSERT INTO diver_highscores (name, score, created_at) VALUES (?, ?, ?);
SELECT name, score, created_at FROM diver_highscores ORDER BY score DESC, created_at ASC LIMIT ?;
```

A tábla neve azért `diver_highscores` (és nem `highscores`), mert a MySQL-ben több alkalmazás osztozik a `progtech` adatbázison: közös adatbázisban minden alkalmazásnak egyedi, előtaggal ellátott táblanév kell, különben összekeverednének az eredmények. A táblát a program hozza létre (code-first), minden érték `?`-rel kerül az SQL-be (`PreparedStatement`: SQL injection ellen), és a `SQLException` `StorageException`-né csomagolva ér a nézethez, ami üzenetet mutat, és a játék megy tovább. Részletesen: a 10. és a 11. heti README.

## 4. Esemény–eseménykezelő párosítások

| Esemény | Komponens | Eseménykezelő | Tevékenység |
| --- | --- | --- | --- |
| W / A / S / D (és a nyilak) lenyomása | `GamePanel` (key binding, `WHEN_IN_FOCUSED_WINDOW`) | `AbstractAction` a `bindKeys`-ben | `game.move(direction)`, `repaint()` (a rajz a `game.getState()` pillanatképből) |
| A `Timer` ütése (50 ms) | `DiverGUI.timer` | `tick()` | `game.tick()`; `game.getState()`; pályaváltáskor `pack()`; `repaint()`; állapotsor a pillanatképből; ha `state.over()`: `timer.stop()`, `gameOver(state)` |
| *Game ▸ New game* (Ctrl+N) | `JMenuItem` | `newGame()` | `game.newGame()` (ugyanaz a `Game`), `gamePanel.updatePreferredSize()`, `pack()`, `timer.restart()` |
| *Game ▸ High scores* (Ctrl+H) | `JMenuItem` | `showHighScores()` | `timer.stop()`; `game.topScores()` → `HighScoresDialog`; `StorageException` → üzenet; `timer.start()` |
| *Game ▸ Exit* (Ctrl+Q) | `JMenuItem` | lambda | `System.exit(0)` |
| A játék vége (a `tick`-ből) | – | `gameOver(state)` | `askName(state.score())` (addig kérdez, amíg a név jó – `Game.isValidName` –, vagy Cancel); `game.saveScore(new SaveScoreRequest(name))`; `showHighScores()`; `newGame()` |
| *OK* a ranglista ablakában | `JButton` (default button) | lambda | `dispose()` |
| Az ablak bezárása | `JFrame` | `EXIT_ON_CLOSE` | kilépés |

## 5. Szekvencia- és állapotdiagramok

### 5.1 Egy lépés

```mermaid
sequenceDiagram
    actor J as Játékos
    participant P as GamePanel (nézet)
    participant G as Game (modell)
    participant S as Shark

    J->>P: W / A / S / D lenyomása (key binding)
    P->>G: move(direction)
    alt vége a játéknak, vagy a célmező szikla / a pályán kívül
        G-->>P: false (nem történt semmi)
    else szabad mező
        G->>G: diver = next
        opt a mezőn gyöngy
            G->>G: tiles[next] = WATER, pearlsLeft--, score++
        end
        alt pearlsLeft == 0
            G->>G: startLevel(következő): új tábla, búvár a kezdőhelyre, cápák a kezdőhelyükre
        else
            loop minden cápára
                G->>S: sees(diver, level)
                S-->>G: igaz / hamis
            end
            opt valamelyik látja
                G->>G: lives--, diver = start, és ha lives == 0, akkor over = true
            end
        end
        G-->>P: true
    end
    P->>P: repaint()
    Note over P,G: a rajzolás a pillanatképből, a nézet nem látja a Shark-okat és a tiles tömböt
    P->>G: getState()
    G-->>P: GameStateDto (mezők, búvár, cápák látótérrel, másolat, nem módosítható)
    P->>P: paintComponent: mezők, látótér, cápák, búvár
```

### 5.2 A játék vége

```mermaid
sequenceDiagram
    actor J as Játékos
    participant T as Timer (50 ms)
    participant GUI as DiverGUI (nézet)
    participant G as Game (modell)
    participant L as Leaderboard (a Game része)
    participant R as JdbcHighScoreRepository
    participant DB as adatbázis

    T->>GUI: tick()
    GUI->>G: tick()
    Note right of G: minden 10. ütemben a cápák lépnek,<br>checkSharks: lives = 0, over = true
    GUI->>G: getState()
    G-->>GUI: GameStateDto (over = true, score = 12, ...)
    GUI->>GUI: gamePanel.repaint(), refreshStatus(state)
    GUI->>T: stop()
    GUI->>J: showInputDialog("Game over! You collected 12 pearls ... Your name:")
    J-->>GUI: "Anna"
    GUI->>G: saveScore(new SaveScoreRequest("Anna"))
    G->>G: előbb a kérés: nem null, isValidName (különben IllegalArgumentException)
    G->>G: utána az állapot: over igaz, még nem mentett (különben IllegalStateException)
    G->>L: save("Anna", 12), a pontszám a Game saját állapotából
    L->>L: isValidName, new HighScore("Anna", 12, now)
    L->>R: save(highScore)
    R->>DB: CREATE TABLE IF NOT EXISTS (első alkalommal)
    R->>DB: INSERT INTO diver_highscores (name, score, created_at) VALUES (?, ?, ?)
    alt SQLException (nem fut a MySQL, ...)
        R-->>L: StorageException
        L-->>G: StorageException
        G-->>GUI: StorageException (az eredmény nem számít mentettnek)
        GUI->>J: "The database is not available: ..."
    else sikerült
        G->>G: scoreSaved = true
    end
    GUI->>G: topScores()
    G->>L: top(TOP_LIMIT = 10), a lista hosszát a backend szabja meg
    L->>R: findTop(10)
    R->>DB: SELECT ... FROM diver_highscores ORDER BY score DESC, created_at ASC LIMIT ?
    DB-->>R: sorok
    R-->>L: List~HighScore~
    L->>L: toDto: helyezés + a modell mezői
    L-->>G: List~HighScoreDto~
    G-->>GUI: List~HighScoreDto~
    GUI->>J: HighScoresDialog (modális)
    J-->>GUI: OK
    GUI->>G: newGame() (ugyanaz a Game: 1. pálya, 3 élet, 0 pont, újra menthető)
    GUI->>G: getState()
    G-->>GUI: GameStateDto
    GUI->>GUI: gamePanel.updatePreferredSize(), frame.pack(), timer.restart()
```

### 5.3 A játék állapotai

```mermaid
stateDiagram-v2
    [*] --> Playing : new Game(repository), 1. pálya, 3 élet, 0 pont

    state Playing {
        [*] --> Safe
        Safe --> Safe : move, szabad mező, gyöngynél score++
        Safe --> Safe : tick, a cápák lépnek, nem látnak
        Safe --> Caught : move vagy tick, egy cápa látja a búvárt
        Caught --> Safe : van még élet, a búvár a kezdőhelyre
        Safe --> LevelDone : move, az utolsó gyöngy
        LevelDone --> Safe : következő pálya, az utolsó után az első
    }

    Caught --> Over : elfogyott az élet
    Over --> Over : move, tick, nem történik semmi
    Over --> Saved : saveScore, a Game a saját pontszámát menti
    Saved --> Saved : újabb saveScore, IllegalStateException
    Over --> [*] : newGame, mentés nélkül, a Game elölről
    Saved --> [*] : newGame, ugyanaz a Game elölről, újra menthető
```

A diagramok forrása és képként az [`uml/`](uml/) mappában: `1-retegek`, `2-osztalydiagram`, `3-szekvencia-lepes`, `4-szekvencia-jatek-vege`, `5-allapotok` (`.mmd`, `.svg`, `.png`).

## 6. Tesztek

70 JUnit teszt, négy osztályban; mind Swing nélkül fut, és a játék tesztjei adatbázis nélkül (a `Game` és a `Leaderboard` tesztjei a közös `InMemoryHighScoreRepository` memóriabeli tárolót kapják).

| Osztály | Db | Mit ellenőriz |
| --- | --- | --- |
| `LevelTest` | 12 | a beolvasás (mezők, kezdőhely, cápák, a `D`/`H`/`V` alatt víz); a másolatok függetlenek a `Level`-től; a hibás pályák elutasítva, a hibaüzenet a sort mondja (nem egyforma sorok, ismeretlen jel, nincs / több kezdőhely, nincs gyöngy, üres); `isPlayable` igaz és hamis esete; `load` rossz sorszámra; **mind a 10 beépített pálya** betölthető, van benne gyöngy és cápa, végigjátszható, és induláskor egy cápa sem látja a kezdőhelyet |
| `GameTest` | 38 | az új játék; a búvár mozgása (víz, szikla, a pálya széle sziklák nélkül is); a gyöngy felvétele (pont, a `Level` nem változik); az utolsó gyöngy után a következő pálya, az utolsó után az első; a cápák ütemre lépnek, sziklánál és a szélen fordulnak, gyöngy fölött átúsznak; elkapás: a cápa elé lépve, a cápa a búvár mellé lépve; a szikla mögé nem lát, oldalra nem lát; az utolsó élet után vége; a vége után semmi nem történik; az idő ütemekben; a cápák listája kívülről nem módosítható. **Ranglista a modellen át:** a `saveScore` a játék saját pontszámát menti levágott névvel; a vége előtt és másodszor `IllegalStateException`, és nem ment semmit; `null` kérés és rossz név `IllegalArgumentException`, utána még menthető; a rossz kérés a még tartó játéknál is `IllegalArgumentException` (előbb a kérés, utána az állapot); a `newGame` mindent visszaállít (a gyöngyöket és a cápákat is), és újra menthető; a `topScores` DTO-kat ad helyezéssel, legfeljebb `TOP_LIMIT` darabot; `isValidName`. **Pillanatkép:** a `getState` a játék állapotát mutatja (mezők, búvár, cápák látótérrel, számok, vége); a látótér sziklánál megáll; a kiadott pillanatkép nem változik a játékkal; a listái nem módosíthatók, és a kapott listákat lemásolja |
| `LeaderboardTest` | 11 | a csomagszintű ranglista-backend memóriabeli tárolóval: a mentett modell neve le van vágva és a mostani időt kapja; a `top` DTO-kat ad helyezéssel, a legjobbal kezdve; a `toDto` a modell mezőit másolja és a helyezést teszi hozzá; az üres, `null`, túl hosszú név elutasítva és nem kerül a tárolóba; `limit` pozitív; `isValidName` |
| `JdbcHighScoreRepositoryTest` | 9 | a tároló ideiglenes SQLite-fájlon: üres tábla; a mentett modell visszajön; a sorrend; a `LIMIT`; a névbe írt SQL csak szöveg; a törlés; két tároló ugyanazt látja; elérhetetlen szerverre `StorageException` |

A játék tesztjei **kis pályákat szövegként** adnak meg (`Level.parse(List.of("#####", "#D..#", "#.H.#", "#.P.#", "#####"))`): a tesztből azonnal látszik, milyen helyzetet vizsgál, és nem kell hozzá fájl. A cápák lépését a `sharkStep` segédmetódus váltja ki (`SHARK_PERIOD` darab `tick`).

## 7. Futtatás

**JDK 17 vagy újabb** kell; az első fordításhoz internet (JUnit, a két JDBC-driver).

- **NetBeans:** *File ▸ Open Project* → a `Diver` mappa → **F6**. Tesztek: **Alt+F6**. (A menü gyorsbillentyűi Windowson és Linuxon Ctrl, macOS-en Cmd.)
- **IntelliJ IDEA:** *File ▸ Open* → a `Diver` mappa → *Open as Project* → *Trust Project*; a `.run/Diver.run.xml` konfiguráció megjelenik, **Shift+F10**. Tesztek: `src/test/java` ▸ *Run 'All Tests'*.
- **Parancssorból** (a `Diver` mappából):

  ```
  mvn compile exec:java        # futtatás
  mvn test                     # 70 teszt
  mvn package                  # target/Diver-1.0-SNAPSHOT-all.jar (kövér jar: a driverek és a pályák benne)
  java -jar target/Diver-1.0-SNAPSHOT-all.jar
  ```

**Adatbázis.** Alapból SQLite (a JDK 24+ natív-hozzáférés figyelmeztetése ellen a futtatási konfigurációk, a tesztek és a kövér jar a `--enable-native-access=ALL-UNNAMED` kapcsolóval indulnak): a `diver.db` fájl a projekt mappájában jön létre az első mentéskor, semmit nem kell beállítani. MySQL-hez: indítsuk a konténert (`docker compose up -d` a projekt mappájából, vagy a 10. heti README `docker run` parancsa), és a `src/main/java/diver/db/Database.java`-ban cseréljük a kommenteket. A program többi része nem változik. Ha az adatbázis nem érhető el, a játék játszható, a mentésnél és a ranglistánál üzenet jelenik meg.
