# Programozási technológia – Félév végi géptermi ZH (minta)

## Elárasztás

**Idő:** 120 perc  
**Segédanyag:** az előadás és a gyakorlat anyagai, a saját programjaid. Internet nincs.

> Ez egy **minta-ZH**: a felépítése, a szintjei és a terjedelme olyan, mint a félév végi géptermi ZH-é. A mintamegoldás leírása a `README.md`-ben van, a teljes (jeles) megoldás a `Flood` mappában, az elégséges, a közepes és a jó szint állapota külön-külön a `Szintek` mappában.

### A játék

Készíts programot, amellyel a következő egyszemélyes játékot lehet játszani.

Adott egy **n × n** mezőből álló tábla, minden mező **hat szín** valamelyikére van színezve, véletlenszerűen. Az **elárasztott terület** a bal felső mezőből oldalszomszédokon (fölötte, alatta, balra, jobbra) át elérhető, **vele azonos színű** mezők összessége; a játék kezdetén ez gyakran csak maga a bal felső mező.

Ha a játékos rákattint egy mezőre, akkor **az elárasztott terület minden mezője felveszi a kattintott mező színét**. Ezzel a terület hozzá is nő az ilyen színű szomszédaihoz: a következő lépéstől azok is a területhez tartoznak. Ha a kattintott mező színe megegyezik a terület színével, nem történik semmi, és ez nem számít lépésnek.

A játék célja, hogy **az egész tábla egyszínű legyen**, minél kevesebb lépésből.

> **Tipp:** az elárasztott területet nem kell külön nyilvántartani. Minden lépésnél kiszámolható egy bejárással (szélességi vagy mélységi bejárás, BFS / DFS) a bal felső mezőből: a már bejárt mezőket egy `boolean[][]` tömbben jelöld, és csak a táblán belüli, azonos színű szomszédokra lépj tovább.

### Követelmények érdemjegyenként

A szintek egymásra épülnek: egy jegyhez az összes alacsonyabb szint követelményét is teljesíteni kell.

#### Elégséges (2) – táblás megjelenésű alapjáték

- **10 × 10**-es tábla, **6 színnel**, amely megjeleníthető vezérlőkkel (pl. `JButton`-ök rácsban) **vagy** kirajzolva (elemi grafika, egérkattintással).
- A hat szín jól láthatóan különbözik.
- A mezőre kattintás a fenti szabály szerint színezi át az elárasztott területet.
- A program folyamatosan mutatja a **lépések számát**.
- A program felismeri, ha a tábla egyszínű lett. Ekkor üzenetben jelzi a győzelmet és a lépésszámot, majd **automatikusan új játékot kezd**.
- Menüből vagy gombbal bármikor lehet **új játékot** kezdeni.

#### Közepes (3) – Model-View architektúra, pályaméretek

- A program **Model-View** szerkezetű (kötelező): a játék szabályai, a tábla állapota, a lépésszám és a győzelem felismerése egy **modell** osztályban (vagy osztályokban) vannak, és a modell **nem használ Swing / AWT osztályt**.
- A nézet csak megjelenít, és továbbítja a felhasználó lépéseit a modellnek; játékállapotot nem tárol.
- A modell értesíti a nézetet a változásokról (pl. feliratkozással / listener-rel), vagy a nézet minden lépés után lekérdezi a modellt.
- A modell, a nézet (és a következő szinten a perzisztencia) külön csomagban legyen.
- **Plusz játékelem – pályaméretek:** a játék **6 × 6, 10 × 10 és 14 × 14**-es táblán is játszható. Új játék indításakor lehessen méretet választani, és az ablak mérete igazodjon a táblához.

#### Jó (4) – eredmények SQL adatbázisban, toplista felugró ablakban

- Győzelem után a program **bekéri a játékos nevét**, és az eredményt (név, táblaméret, lépésszám, a játék időpontja) elmenti egy adatbázisba: **SQLite vagy MySQL**, amelyiket választod, illetve amelyik a gépeden elérhető.
- A nevet a program ellenőrizze: nem lehet üres, és legfeljebb 30 karakter hosszú. Érvénytelen név esetén kérdezzen rá újra.
- Az SQL-utasításokban a felhasználótól származó adat **csak `PreparedStatement` paraméterként** szerepelhet, string-összefűzéssel nem.
- A táblát a program hozza létre, ha még nem létezik (`CREATE TABLE IF NOT EXISTS ...`): ez az ajánlott, *code first* megoldás. Kivétel: ha a MySQL-t a mellékelt `mysql-elokeszites.sql`-lel készíted elő, az a táblát is létrehozza, ekkor a programodnak ezt nem kell megtennie (ld. a **Kiegészítés**t a feladatlap végén).
- Egy menüpontból **előugró ablakban** (pl. `JDialog` vagy `JOptionPane`) megjeleníthető a **toplista**: az aktuális táblaméret 10 legjobb eredménye, **a legkevesebb lépés a legjobb**.
- Az SQL-utasítások és a JDBC-hívások egy külön osztályban (perzisztencia réteg) legyenek, ne a nézetben vagy a játék modelljében.
- **A nézet az adatbázist nem hívhatja közvetlenül**, csak a backenden keresztül, és **egyetlen backend-objektumot kap és hív: a játék modelljét**. A megnyert játék eredményét a modell menti el maga (pl. egy toplista-osztállyal) a perzisztencia réteg segítségével, és a toplistát is a modell adja a nézetnek. A nézet így nem lát SQL-t, `Connection`-t és `SQLException`-t, és sem a perzisztencia réteg, sem a toplista osztályait nem használja.
- A nézet és a backend között **DTO-k** (egyszerű adatobjektumok, pl. `record`-ok) mennek át: a toplistát a nézet DTO-k listájaként kapja (pl. `ScoreDto`), mentéskor pedig egy **kérés-DTO-t** küld, amely csak a nevet tartalmazza (pl. `SaveScoreRequest`); a lépésszámot és a táblaméretet a backend a saját, véget ért játékából veszi.
- *Ajánlott, de nem kötelező:* a játék állapotát is DTO-ként add a nézetnek, egy változtathatatlan pillanatképben (pl. `GameStateDto` a `getState()` metódusból), így a nézet a modell belső objektumait (pl. a táblát) meg sem kapja; a nézet ilyenkor csak parancsokat küld (pl. `select(sor, oszlop)`, `newGame(méret)`), és a pillanatképből rajzol.

#### Jeles (5) – a játék teljes funkcionalitása

- Egy **Timer** (`javax.swing.Timer`) méri a játék kezdete óta eltelt időt, ezt a program folyamatosan mutatja (pl. `01:15`).
- **Lépéskorlát:** a táblát legfeljebb **15 (6 × 6), 25 (10 × 10), illetve 35 (14 × 14) lépésből** kell egyszínűvé tenni. A program mutatja a lépésszámot a korláttal együtt (pl. `Steps: 7/25`). Ha a lépések elfogytak, és a tábla nem egyszínű, a játékos **vesztett**: a program ezt üzenetben jelzi, majd új játékot kezd. Elvesztett játék nem kerül a toplistára.
- **Új szabály – festékcsepp:** minden **15. másodpercben** a gép egy **véletlenszerű, az elárasztott területen kívüli** mezőt átfest egy másik, véletlenszerű színre. Ez nem számít bele a játékos lépésszámába. A program jelezze, melyik mezőt festette át. (Ha emiatt lesz egyszínű a tábla, az is győzelem.)
- Az adatbázisba a **játékidő** is kerüljön be. A toplistát a felugró ablakban **táblaméretenként** lehessen megnézni (pl. egy legördülő listával). Sorrend: kevesebb lépés a jobb, egyenlő lépésszámnál a rövidebb idő.

### Megjegyzések

- Kiinduló projektnek a repó **`ZH-kiindulo`** mappája használható (**JDK 21 vagy újabb** kell hozzá): NetBeansben, IntelliJ IDEA-ban és VS Code-ban is beállítás nélkül megnyitható és futtatható, a `pom.xml`-je már tartalmazza az SQLite és a MySQL JDBC-meghajtóját is, így bármelyiket választod, csak a kódot kell megírnod. Saját projekthez a meghajtók jarjai is megvannak a mappájában (`jdbc-meghajtok`). A használatát a mappa `README.md`-je írja le.
- **SQLite vagy MySQL**, amelyiket választod, illetve amelyik a gépeden elérhető; a kettő között csak a kapcsolódás és egy-két SQL-részlet más, a többi JDBC-hívás ugyanaz (`PreparedStatement`, `ResultSet` stb.).
  - **SQLite:** az adatbázis egyetlen fájl (pl. `flood.db`), szerver, felhasználó vagy jelszó nem kell hozzá; ha a fájl nem létezik, az első kapcsolódáskor létrejön.
    ```java
    Connection connection = DriverManager.getConnection("jdbc:sqlite:flood.db");
    ```
  - **MySQL:** futó szerver kell hozzá: a gyakorlaton használt Docker-konténer, vagy Docker nélkül a MySQL Workbench-csel telepített MySQL-szerver, illetve az XAMPP (ld. a **Kiegészítés**t a feladatlap végén). A táblát ekkor is a program hozza létre, vagy kivételesen a mellékelt szkript.
    ```java
    Connection connection = DriverManager.getConnection(
            "jdbc:mysql://localhost:3306/progtech", "progtech", "progtech");
    ```
  - Az automatikusan növekvő azonosító a két adatbázisban másképp írandó: SQLite-ban `id INTEGER PRIMARY KEY AUTOINCREMENT`, MySQL-ben `id INT AUTO_INCREMENT PRIMARY KEY`.
- **Tesztet nem kell írni**, és dokumentáció sem kell, de a kód legyen olvasható, a szerkezete egyértelmű.
- A program fordítási hiba nélkül induljon. Ami nem fordul, azt nem tudjuk értékelni.

### Kiegészítés: MySQL-szerver előkészítése

Csak akkor kell, ha **MySQL-t** választasz. A program mindhárom esetben ugyanazzal a sorral kapcsolódik (`jdbc:mysql://localhost:3306/progtech`, felhasználó és jelszó: `progtech`), a kódban semmit nem kell átírni. A szerver alapból a **3306**-os porton fut; egyszerre csak egy MySQL-szerver futhat rajta (ha kettő is van a gépen, a másikat állítsd le).

> **Miért van mellékelve szkript, és miért nem ez az ajánlott megoldás?**
>
> A jó gyakorlat a **code first** megközelítés: a program maga hozza létre a tábláját (`CREATE TABLE IF NOT EXISTS ...`), az adatbázist és a felhasználót pedig a szerver beállítása adja (a Docker-konténernél a környezeti változók). Így a program bármelyik üres adatbázison magától elindul, a tábla szerkezete a kóddal együtt változik, és nincs külön kézi lépés, amit el lehet felejteni vagy rosszul lehet lefuttatni.
>
> ZH-körülmények között viszont kevés az idő, és nem mindenkinek van Dockere: a MySQL Workbench-csel vagy XAMPP-pal telepített szerveren az adatbázist és a felhasználót amúgy is kézzel kellene létrehozni. Ezért itt **kivételesen ez az út is rendben van**: a `mysql-elokeszites.sql` **mindent létrehoz** (az adatbázist, a felhasználót és a táblát is), a programodnak csak kapcsolódnia kell, nem kell ellenőriznie vagy létrehoznia semmit. Valós projektben viszont ne így csináld.
>
> A szkript a **legszűkebb jogosultság** elvét követi, ahogy valós környezetben is kell: a `progtech` felhasználó csak `SELECT` (a toplista), `INSERT` (az eredmény mentése) és `CREATE` jogot kap. A `CREATE` azért kell, hogy a code first program is működjön: a `CREATE TABLE IF NOT EXISTS` akkor is ellenőrzi ezt a jogot, ha a tábla már létezik. Minden jog (`GRANT ALL`) nem kell, és kerülendő. Ha a programod mást is csinál (pl. töröl), csak azt az egy jogot add hozzá, a szkript mintájára mind a négy címre (pl. `GRANT DELETE ON progtech.* TO 'progtech'@'localhost';`, és ugyanígy `127.0.0.1`, `::1`, `%`).

#### a) Docker (a gyakorlaton használt konténer)

A 10. heti gyakorlat mappájában (`10/HighScores`): `docker compose up -d`. Ugyanez a mappa nélkül, egyetlen paranccsal:

    docker run --name progtech-mysql -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=progtech
        -e MYSQL_USER=progtech -e MYSQL_PASSWORD=progtech -p 3306:3306 -d mysql:latest

(egy sorba írva). A konténer az adatbázist és a felhasználót magától létrehozza, a táblát pedig a programod (code first). Ha kivételesen a szkripttel hoznád létre a táblát, a konténerben is lefuttathatod (a szkript mappájából):

    docker cp mysql-elokeszites.sql progtech-mysql:/tmp/
    docker exec progtech-mysql sh -c "mysql -uroot -proot < /tmp/mysql-elokeszites.sql"

Docker Desktopban a konténer zöld (*Running*) állapota mutatja, hogy fut.

#### b) MySQL Workbench (telepített MySQL-szerverrel)

A Workbench csak kliens: a gépen egy **MySQL Server** is kell (Windowson a *MySQL Installer* mindkettőt telepíti, a root jelszót a telepítéskor kell megadni).

1. Fusson a szerver: Windowson a *Szolgáltatások* (Services) között a MySQL szolgáltatás (pl. `MySQL80`, a neve a verziótól függ) *Running*, vagy a Workbenchben *Server ▸ Startup/Shutdown* ▸ *Start Server*.
2. A Workbench kezdőlapján kattints a *Local instance …* csempére, és lépj be **root**-ként.
3. *File ▸ Open SQL Script…* ▸ a mellékelt `mysql-elokeszites.sql`, majd a villám ikon (*Execute*).
4. A bal oldali *Schemas* panelen frissítés után megjelenik a `progtech` adatbázis, benne a `flood_scores` tábla.

#### c) XAMPP Control Panel

Az XAMPP MySQL helyett **MariaDB**-t tartalmaz; a MySQL-meghajtó és a `jdbc:mysql://` URL ezzel is működik.

1. Az XAMPP Control Panelben a **MySQL** sorában *Start* (a sor zöld lesz, a *Port(s)* oszlopban `3306`). A phpMyAdminhoz az **Apache** sorában is *Start*.
2. A MySQL sorában *Admin*: megnyílik a phpMyAdmin a böngészőben (alapból a root jelszava üres).
3. Felül az *SQL* fül: másold be a `mysql-elokeszites.sql` tartalmát, majd *Indítás* (*Go*). (Vagy az *Importálás* (*Import*) fülön válaszd ki a fájlt.)
4. Bal oldalt megjelenik a `progtech` adatbázis, benne a `flood_scores` tábla.

Apache nélkül is megy: a Control Panel *Shell* gombjával nyíló parancssorban `mysql -u root`, majd a `mysql-elokeszites.sql` tartalmának bemásolása.

A `mysql-elokeszites.sql` létrehozza a `progtech` adatbázist, a `progtech` felhasználót (jelszó: `progtech`) és a **`flood_scores`** táblát. Többször is lefuttatható, a már elmentett eredményeket nem törli. A tábla oszlopai: `id` (automatikus), `name` (a név, 1–30 karakter), `board_size` (a táblaméret: 6, 10 vagy 14), `steps` (a lépésszám), `seconds` (a játékidő másodpercben, a Jeles szinthez), `played_at` (a játék időpontja, `DATETIME`; Java-ból `setTimestamp`). A Jeles szint oszlopa üresen maradhat, amíg nem töltöd ki. Ha a szkriptet használod, a programod ezekkel az oszlopnevekkel dolgozzon.
