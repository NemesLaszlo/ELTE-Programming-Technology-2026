# Elárasztás – a megoldás szintenként

A minta-ZH szintjei egymásra épülnek, és a megoldás is így készült: minden szint az előzőt bővíti. Ebben a mappában az **elégséges**, a **közepes** és a **jó** szint állapota van, mindegyik külön, önállóan megnyitható és futtatható Maven-projekt. A **jeles** szint, vagyis a teljes megoldás a [`../Flood`](../Flood/) mappában van, a részletes leírása a [`../README.md`](../README.md)-ben.

| Mappa | Szint | Projekt (`artifactId`) |
|---|---|---|
| `2-elegseges` | Elégséges (2) – táblás alapjáték | `flood-2` |
| `3-kozepes` | Közepes (3) – Model-View, pályaméretek | `flood-3` |
| `4-jo` | Jó (4) – adatbázis, toplista felugró ablakban | `flood-4` |
| `../Flood` | Jeles (5) – a teljes játék | `flood` |

Mindegyik projekt ugyanúgy nyitható meg, mint a teljes megoldás: NetBeansben *File ▸ Open Project*, IntelliJ IDEA-ban *File ▸ Open*, VS Code-ban *File ▸ Open Folder…*, mindig **a projekt mappájával** (ahol a `pom.xml` van). A futtatási beállítás mindhárom IDE-ben **Flood** néven jelenik meg, a főosztály mindenhol `flood.Flood`. Tesztek nincsenek: a ZH-n tesztet nem kell írni.

Érdemes a szinteket sorban, egymás mellett megnézni: így látszik, hogy egy jó szerkezetű program hogyan bővíthető úgy, hogy a korábbi részeihez alig kell nyúlni.

---

## 2 – Elégséges: táblás alapjáték

**Feladat:** 10 × 10-es tábla hat színnel, kattintásra az elárasztott terület átszíneződik, a lépések száma látszik, győzelemkor üzenet és automatikusan új játék, menüből új játék.

**Felépítés:** egyetlen csomag (`flood`), két osztály.

| Osztály | Feladat |
|---|---|
| `Flood` | `main`: beállítja a kinézetet, és megnyitja az ablakot az eseménykezelő szálon (EDT) |
| `GameWindow` | az ablak, a 10 × 10 gomb, az állapotsor és a menü, **és a játék szabályai is**: a színek tömbje (`int[][] colors`), a lépésszám, a terület bejárása (`region`, BFS), az elárasztás (`select`) és a győzelem felismerése |

Az elégségeshez ennyi elég, de látszik a gyengéje: a játék állapota és szabályai a felület osztályában vannak, így sem a felülettől függetlenül nem használhatók, sem könnyen nem bővíthetők (pl. több pályamérettel). A következő szint ezt bontja szét.

A színeket már itt is sorszámként (0–5) tároljuk, nem `java.awt.Color`-ként: így a következő szinten a tömb gond nélkül átvihető a Swing nélküli modellbe, a színek pedig a nézetben maradnak.

---

## 3 – Közepes: Model-View, pályaméretek

**Feladat:** Model-View szerkezet (a modell nem használ Swinget, a nézet nem tárol játékállapotot, a modell értesíti a nézetet), külön csomagok; plusz játékelem: 6 × 6, 10 × 10 és 14 × 14-es tábla, az ablak igazodik a mérethez.

**Ami változik a 2-es szinthez képest:**

| Csomag | Osztály | Feladat |
|---|---|---|
| `flood.model` | `Board` | a tábla: a színek, a terület bejárása (`region`), az elárasztás (`flood`), az egyszínűség (`isUniform`); a 2-es szint `GameWindow`-jából kiemelt szabályok |
| | `BoardSize` | enum a három mérettel; így „rossz” méretet nem lehet átadni |
| | `GameListener` | a modell értesítései: `gameChanged()`, `gameWon(steps)` (observer minta) |
| | `GameModel` | a játékmenet: új játék adott mérettel, lépés (`select`), lépésszám, győzelem; lekérdezők a nézetnek (`colorAt`, `getSteps`, `getFlooded` …) |
| `flood.view` | `GameWindow` | ablak, menü (*New game ▸ 6x6 / 10x10 / 14x14*), állapotsor; feliratkozik a modellre |
| | `BoardView` | a gombrács; új méretnél újraépül (`rebuild`), változáskor átszíneződik (`refresh`) |

A nézet minden kattintást a modellnek továbbít (`model.select(row, col)`), a modell pedig értesíti a nézetet (`gameChanged`), amely ekkor újrarajzol. A győzelmi üzenetet a nézet `invokeLater`-rel, a modell hívásának befejeződése után mutatja, hogy az új játék ne a modell saját metódusa közben induljon.

---

## 4 – Jó: eredmények adatbázisban, toplista felugró ablakban

**Feladat:** győzelem után névbekérés (1–30 karakter, érvénytelennél újra kérdez), mentés SQLite-ba vagy MySQL-be (név, táblaméret, lépésszám, időpont) `PreparedStatement`-tel, a táblát a program hozza létre; menüből felugró toplista (az aktuális méret 10 legjobb eredménye); SQL külön rétegben; a nézet csak a modellt hívja, DTO-kon keresztül.

**Ami hozzájön a 3-as szinthez képest:**

| Csomag | Osztály | Feladat |
|---|---|---|
| `flood.model` | `GameStateDto` | a játék állapota pillanatképként (ajánlott): a nézet ebből rajzol, a modell lekérdezői helyett |
| | `SaveScoreRequest` | kérés-DTO: a nézet csak a nevet küldi |
| | `ScoreDto` | a toplista egy sora a nézetnek, a helyezéssel |
| | `Score` | a tárolt sor modellje (a backend belső ügye) |
| | `Leaderboard` | a toplista szabályai: név-ellenőrzés, mentés az időponttal, top 10 DTO-ként (csomagszintű) |
| | `ScoreRepository` | interfész: amit a backend a tárolótól vár |
| | `StorageException` | a tárolás hibája, a `SQLException` helyett |
| `flood.persistence` | `JdbcScoreRepository` | SQLite: `CREATE TABLE IF NOT EXISTS`, `INSERT`, `SELECT … ORDER BY steps LIMIT ?` |
| `flood.view` | `ScoreDialog` | a felugró toplista (`JDialog`, `JTable`) |

A `GameModel` lesz a backend **egyetlen belépési pontja**: a nézet a mentést (`saveScore(new SaveScoreRequest(name))`) és a toplistát (`topScores(size)`) is tőle kéri. A lépésszámot és a táblaméretet a modell a saját, véget ért játékából veszi, így a felület nem menthet kitalált eredményt. A `main` itt adja át a modellnek a konkrét tárolót: `new GameModel(new JdbcScoreRepository("flood.db"))`.

---

## 5 – Jeles: a teljes játék

A teljes megoldás a [`../Flood`](../Flood/) mappában van. **Ami hozzájön a 4-es szinthez képest:**

- `GameWindow`: `javax.swing.Timer`, amely másodpercenként a modell `tick()`-jét hívja; az idő az állapotsorban (`Time: 01:15`), a lépésszám a korláttal (`Steps: 7/25`), a festékcsepp helye piros üzenetként; a toplista megnyitásakor az óra megáll.
- `BoardSize`: a mérethez tartozó lépéskorlát (15 / 25 / 35).
- `GameModel`: `tick()` és az eltelt idő; vereség, ha elfogyott a lépéskorlát; festékcsepp 15 másodpercenként a területen kívül; csak megnyert játék menthető.
- `GameListener`: `gameLost(steps, seconds)` és `paintDropped(row, col)`; a `gameWon` az időt is megkapja.
- Az adatbázisban és a DTO-kban a játékidő (`seconds`); a toplista sorrendje: lépésszám, majd idő.
- `ScoreDialog`: méretválasztó (`JComboBox`) és időoszlop.

A 4-es szint szerkezetéhez nem kellett hozzányúlni, csak bővíteni: ez a rétegek és a DTO-határ haszna.
