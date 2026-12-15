# Színezős sakk – a megoldás szintenként

A minta-ZH szintjei egymásra épülnek, és a megoldás is így készült: minden szint az előzőt bővíti. Ebben a mappában az **elégséges**, a **közepes** és a **jó** szint állapota van, mindegyik külön, önállóan megnyitható és futtatható Maven-projekt. A **jeles** szint, vagyis a teljes megoldás a [`../ColoringChess`](../ColoringChess/) mappában van, a részletes leírása a [`../README.md`](../README.md)-ben.

| Mappa | Szint | Projekt (`artifactId`) |
|---|---|---|
| `2-elegseges` | Elégséges (2) – 8 × 8-as alapjáték | `coloringchess-2` |
| `3-kozepes` | Közepes (3) – Model-View, táblaméretek, a bástyák képe | `coloringchess-3` |
| `4-jo` | Jó (4) – a győztes pontszáma adatbázisban, toplista felugró ablakban | `coloringchess-4` |
| `../ColoringChess` | Jeles (5) – a teljes játék | `coloringchess` |

Mindegyik projekt ugyanúgy nyitható meg, mint a teljes megoldás: NetBeansben *File ▸ Open Project*, IntelliJ IDEA-ban *File ▸ Open*, VS Code-ban *File ▸ Open Folder…*, mindig **a projekt mappájával** (ahol a `pom.xml` van). A futtatási beállítás mindhárom IDE-ben **ColoringChess** néven jelenik meg, a főosztály mindenhol `coloringchess.ColoringChess`. Tesztek nincsenek: a ZH-n tesztet nem kell írni.

Érdemes a szinteket sorban, egymás mellett megnézni: így látszik, hogy egy jó szerkezetű program hogyan bővíthető úgy, hogy a korábbi részeihez alig kell nyúlni.

---

## 2 – Elégséges: 8 × 8-as alapjáték

**Feladat:** 8 × 8-as tábla, kódban létrehozva; a bástya csak vízszintesen vagy függőlegesen mozog, a bástyák nem léphetnek egymásra; a megtett út a játékos színére színeződik; a program felismeri a játék végét, gratulál a győztesnek vagy döntetlent hirdet; új játék kilépés nélkül.

**Felépítés:** egyetlen csomag (`coloringchess`), két osztály.

| Osztály | Feladat |
|---|---|
| `ColoringChess` | `main`: beállítja a kinézetet, és megnyitja az ablakot az eseménykezelő szálon (EDT) |
| `GameWindow` | az ablak, a 8 × 8 gomb, az állapotsor és a menü, **és a játék szabályai is**: a mezők állapota (`int[][] cells`), a bástyák helye, a soron következő játékos, a lépés szabályossága (`isLegalMove`), a lépés és a színezés (`select`), a játék vége (`gameOver`) |

A bástyákat itt még egy betű jelzi (`W`, `B`), a képek a következő szinten jönnek. A soron következő bástya lehetséges célmezőit zöld keret emeli ki: ehhez a nézet minden mezőre megkérdezi a saját `isLegalMove`-ját.

Az elégségeshez ennyi elég, de látszik a gyengéje: a játék állapota és szabályai a felület osztályában vannak, így sem a felülettől függetlenül nem használhatók, sem könnyen nem bővíthetők (pl. több táblamérettel). A következő szint ezt bontja szét.

A mezők állapotát már itt is sorszámként (`EMPTY`, `WHITE`, `BLACK`) tároljuk, nem `java.awt.Color`-ként: így a következő szinten a tömb gond nélkül átvihető a Swing nélküli modellbe, a színek pedig a nézetben maradnak.

---

## 3 – Közepes: Model-View, táblaméretek, a bástyák képe

**Feladat:** Model-View szerkezet (a modell nem használ Swinget, a nézet nem tárol játékállapotot, a modell értesíti a nézetet), külön csomagok; új játéknál 4 × 4, 6 × 6 vagy 8 × 8-as tábla; a bástyák a mellékelt képekkel.

**Ami változik a 2-es szinthez képest:**

| Csomag | Osztály | Feladat |
|---|---|---|
| `coloringchess.model` | `Player` | enum a két játékossal (`WHITE`, `BLACK`): a másik játékos (`other`), a mezők színe (`cellState`) |
| | `CellState` | enum: `EMPTY`, `WHITE`, `BLACK` – a 2-es szint sorszámai helyett |
| | `Position` | record: egy mező helye (sor, oszlop); így a bástya helye egy érték, nem két tömbelem |
| | `Board` | a tábla: a mezők, a bástyák, a lehetséges lépések (`legalMoves`), a lépés és a színezés (`move`), a megtelés (`isFull`); a 2-es szint `GameWindow`-jából kiemelt szabályok |
| | `BoardSize` | enum a három mérettel; így „rossz” méretet nem lehet átadni |
| | `GameListener` | a modell értesítései: `gameChanged()`, `gameWon(winner, w, b)`, `gameDrawn(w, b)` (observer minta) |
| | `GameModel` | a játékmenet: új játék adott mérettel, lépés (`select`), ki következik, a játék vége; lekérdezők a nézetnek (`cellAt`, `rookOf`, `isLegalMove`, `cellsOf` …) |
| `coloringchess.view` | `GameWindow` | ablak, menü (*New game ▸ 4x4 / 6x6 / 8x8*), állapotsor; feliratkozik a modellre |
| | `BoardView` | a gombrács a bástyák képével; új méretnél újraépül (`rebuild`), változáskor frissül (`refresh`) |

A nézet minden kattintást a modellnek továbbít (`model.select(row, col)`), a modell pedig értesíti a nézetet (`gameChanged`), amely ekkor újrarajzol. A játék végének üzenetét a nézet `invokeLater`-rel, a modell hívásának befejeződése után mutatja, hogy az új játék ne a modell saját metódusa közben induljon.

**A képek:** a `castle-white.png` és a `castle-black.png` a `src/main/resources/images` mappába került; a `BoardView` erőforrásként tölti be őket (`getResourceAsStream`), és a mező méretére kicsinyíti. A tábla képpontban mindig 480 × 480, a mezők mérete igazodik a táblamérethez.

---

## 4 – Jó: a győztes pontszáma adatbázisban, toplista felugró ablakban

**Feladat:** a játék végén a győztes nevének bekérése, a pontszáma eggyel nő az SQL adatbázisban; a névbekérő ablak bezárására automatikusan új játék; menüből előugró toplista. SQL külön rétegben, a nézet csak a modellt hívja, DTO-kon keresztül.

**Ami hozzájön a 3-as szinthez képest:**

| Csomag | Osztály | Feladat |
|---|---|---|
| `coloringchess.model` | `GameStateDto` | a játék állapota pillanatképként: a nézet ebből rajzol, a modell lekérdezői helyett; a lehetséges lépéseket is tartalmazza |
| | `SaveScoreRequest` | kérés-DTO: a nézet csak a nevet küldi |
| | `ScoreDto` | a toplista egy sora a nézetnek, a helyezéssel |
| | `Score` | a tárolt sor modellje: név és győzelmek száma (a backend belső ügye) |
| | `Leaderboard` | a toplista szabályai: név-ellenőrzés, a győzelem mentése, top 10 DTO-ként (csomagszintű) |
| | `ScoreRepository` | interfész: amit a backend a tárolótól vár (`addWin`, `findTop`) |
| | `StorageException` | a tárolás hibája, a `SQLException` helyett |
| `coloringchess.persistence` | `JdbcScoreRepository` | SQLite: `CREATE TABLE IF NOT EXISTS`, `UPDATE … SET wins = wins + 1`, ha kell `INSERT`, `SELECT … ORDER BY wins DESC LIMIT ?` |
| `coloringchess.view` | `ScoreDialog` | a felugró toplista (`JDialog`, `JTable`) |

A `GameModel` lesz a backend **egyetlen belépési pontja**: a nézet a mentést (`saveScore(new SaveScoreRequest(name))`) és a toplistát (`topScores()`) is tőle kéri. Hogy volt-e győztes, azt a modell a saját, véget ért játékából tudja, így a felület nem adhat pontot egy döntetlenért. A `main` itt adja át a modellnek a konkrét tárolót: `new GameModel(new JdbcScoreRepository("coloringchess.db"))`. A 3-as szint lekérdezői (`cellAt`, `rookOf`, `isLegalMove`, `cellsOf` …) helyett a nézet a `getState()` pillanatképéből dolgozik.

---

## 5 – Jeles: a teljes játék

A teljes megoldás a [`../ColoringChess`](../ColoringChess/) mappában van. **Ami hozzájön a 4-es szinthez képest:**

- `CellState`: a `BLOCKED` állapot; a `BoardView` a blokkolt mezőket majdnem feketén rajzolja.
- `Board`: a blokkolt mezők véletlen elhelyezése (`create`), úgy, hogy a szabad mezők összefüggők maradjanak (`isConnected`, szélességi bejárás); a lépések a blokkolt mezőnél is megállnak; `hasMoves`.
- `GameModel`: `tick()` és a hátralévő idő (`GAME_SECONDS = 60`); ha lejár, a játék győztes nélkül véget ér. Ha a soron következő bástyát körbezárják, kimarad (`skipped`), és újra az előző játékos lép.
- `GameListener`: `timeUp()`.
- `GameStateDto`: `remainingSeconds` és `skipped`.
- `GameWindow`: `javax.swing.Timer`, amely másodpercenként a modell `tick()`-jét hívja; a hátralévő idő az állapotsorban (`Time left: 00:42`), a kimaradás piros üzenetként; lejárt időnél üzenet és új játék; a toplista megnyitásakor az óra megáll.

A 4-es szint szerkezetéhez nem kellett hozzányúlni, csak bővíteni: ez a rétegek és a DTO-határ haszna.
