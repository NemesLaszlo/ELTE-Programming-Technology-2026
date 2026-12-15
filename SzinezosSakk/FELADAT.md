# Programozási technológia – Zárthelyi dolgozat (hivatalos minta)

## Színezős sakk

**Idő:** 120 perc

> Ez a **hivatalos minta-ZH** feladatlapja szövegként; az eredeti a [`FELADAT.pdf`](FELADAT.pdf). A mellékelt képek a `castle-white.png` és a `castle-black.png`. A mintamegoldás leírása a `README.md`-ben van, a teljes (jeles) megoldás a `ColoringChess` mappában, az elégséges, a közepes és a jó szint állapota külön-külön a `Szintek` mappában. A feladatlap után a **Megjegyzések** és a **Kiegészítés** már nem a hivatalos szöveg része: a gyakorláshoz adnak segítséget.

### Feladat

Készítsük el a következő két játékos Java swing alkalmazást. A tábla **n × n** darab mezőből áll, kezdetben színezetlenül. A két átellenes sarokban egy világos és egy sötét bástya van. A játékosok felváltva lépnek a saját bástyájukkal vízszintes vagy függőleges irányban. A bástyák nem léphetnek egymásra. A bástya által megtett út átszíneződik a játékos saját színére. A játék akkor ér véget, amikor minden mező színt kapott. Az a játékos nyer, akinek a játék végén több általa színezett mezője van (azonos mennyiség esetén az eredmény döntetlen). A játékteret kódban kell létrehozni, az ablak többi részéhez használható GUI tervező.

### Részfeladatok

2. A program jelenítse meg a táblát, melynek mérete 8×8 legyen. Legyen lehetőség új játékot kezdeni kilépés nélkül. A bástya csak vízszintesen vagy függőlegesen tudjon mozogni. A játék ismerje fel a játék végét, és ekkor gratuláljon a győztesnek (vagy hirdessen döntetlent, döntetlen esetén).
3. A programot Model-Nézet architektúrában implementáljuk, és új játék indításakor legyen lehetősége a felhasználónak a játéktábla méretét megadni, amely 4×4, 6×6, vagy 8×8 lehet. Használjuk a mellékelt képeket a bástyák megjelenítéséhez.
4. A játék végén a program kérje be a győztes játékos nevét, és növelje meg az SQL adatbázisban a pontszámát eggyel. Ezen ablak bezárására automatikusan kezdődjön új játék. A toplistát menüből lehessen megjeleníteni előugró ablakban.
5. A játék kezdetekor az n × n méretű táblán legyen véletlenszerűen elhelyezve n darab blokkolt hely. Ezekre a helyekre és a másik bástyájára nem lehet lépni, sem rajtuk áthaladni. A játék tartson egy percig, és jelenítse meg a hátralévő játékidőt. Ha kifutunk az időből, előugró üzenet jelezze, és automatikusan kezdődjön új játék.

### Megjegyzések

- A részfeladatok sorszáma az érdemjegy, és a szintek egymásra épülnek: egy jegyhez az összes alacsonyabb sorszámú részfeladatot is meg kell oldani.
- Kiinduló projektnek a repó **`ZH-kiindulo`** mappája használható (**JDK 21 vagy újabb** kell hozzá): NetBeansben, IntelliJ IDEA-ban és VS Code-ban is beállítás nélkül megnyitható és futtatható, a `pom.xml`-je már tartalmazza az SQLite és a MySQL JDBC-meghajtóját is, így bármelyiket választod, csak a kódot kell megírnod. Saját projekthez a meghajtók jarjai is megvannak a mappájában (`jdbc-meghajtok`). A használatát a mappa `README.md`-je írja le.
- **A mellékelt képek:** másold őket a projektbe a `src/main/resources` alá (pl. `src/main/resources/images/castle-white.png`), és erőforrásként töltsd be őket (pl. `getClass().getResource("/images/castle-white.png")`). Így minden IDE-ben és a munkakönyvtártól függetlenül megtalálja őket a program.
- **SQLite vagy MySQL**, amelyiket választod, illetve amelyik a gépeden elérhető; a kettő között csak a kapcsolódás és egy-két SQL-részlet más, a többi JDBC-hívás ugyanaz (`PreparedStatement`, `ResultSet` stb.).
  - **SQLite:** az adatbázis egyetlen fájl (pl. `coloringchess.db`), szerver, felhasználó vagy jelszó nem kell hozzá; ha a fájl nem létezik, az első kapcsolódáskor létrejön.
    ```java
    Connection connection = DriverManager.getConnection("jdbc:sqlite:coloringchess.db");
    ```
  - **MySQL:** futó szerver kell hozzá: a gyakorlaton használt Docker-konténer, vagy Docker nélkül a MySQL Workbench-csel telepített MySQL-szerver, illetve az XAMPP (ld. a **Kiegészítés**t a feladatlap végén). A táblát ekkor is a program hozza létre, vagy kivételesen a mellékelt szkript.
    ```java
    Connection connection = DriverManager.getConnection(
            "jdbc:mysql://localhost:3306/progtech", "progtech", "progtech");
    ```
  - Az automatikusan növekvő azonosító a két adatbázisban másképp írandó: SQLite-ban `id INTEGER PRIMARY KEY AUTOINCREMENT`, MySQL-ben `id INT AUTO_INCREMENT PRIMARY KEY`.
- Az SQL-utasításokban a felhasználótól származó adat (a név) **csak `PreparedStatement` paraméterként** szerepeljen, string-összefűzéssel ne.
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
> A szkript a **legszűkebb jogosultság** elvét követi, ahogy valós környezetben is kell: a `progtech` felhasználó csak `SELECT` (a toplista), `INSERT` (új játékos az első győzelmével), `UPDATE` (a pontszám növelése) és `CREATE` jogot kap. A `CREATE` azért kell, hogy a code first program is működjön: a `CREATE TABLE IF NOT EXISTS` akkor is ellenőrzi ezt a jogot, ha a tábla már létezik. Minden jog (`GRANT ALL`) nem kell, és kerülendő. Ha a programod mást is csinál (pl. töröl), csak azt az egy jogot add hozzá, a szkript mintájára mind a négy címre (pl. `GRANT DELETE ON progtech.* TO 'progtech'@'localhost';`, és ugyanígy `127.0.0.1`, `::1`, `%`).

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
4. A bal oldali *Schemas* panelen frissítés után megjelenik a `progtech` adatbázis, benne a `coloringchess_scores` tábla.

#### c) XAMPP Control Panel

Az XAMPP MySQL helyett **MariaDB**-t tartalmaz; a MySQL-meghajtó és a `jdbc:mysql://` URL ezzel is működik.

1. Az XAMPP Control Panelben a **MySQL** sorában *Start* (a sor zöld lesz, a *Port(s)* oszlopban `3306`). A phpMyAdminhoz az **Apache** sorában is *Start*.
2. A MySQL sorában *Admin*: megnyílik a phpMyAdmin a böngészőben (alapból a root jelszava üres).
3. Felül az *SQL* fül: másold be a `mysql-elokeszites.sql` tartalmát, majd *Indítás* (*Go*). (Vagy az *Importálás* (*Import*) fülön válaszd ki a fájlt.)
4. Bal oldalt megjelenik a `progtech` adatbázis, benne a `coloringchess_scores` tábla.

Apache nélkül is megy: a Control Panel *Shell* gombjával nyíló parancssorban `mysql -u root`, majd a `mysql-elokeszites.sql` tartalmának bemásolása.

A `mysql-elokeszites.sql` létrehozza a `progtech` adatbázist, a `progtech` felhasználót (jelszó: `progtech`) és a **`coloringchess_scores`** táblát. Többször is lefuttatható, a már elmentett pontszámokat nem törli. A tábla játékosonként egy sort tárol, az oszlopai: `id` (automatikus), `name` (a játékos neve, 1–30 karakter, egyedi), `wins` (a pontszáma: a győzelmei száma). Győzelemkor a meglévő játékos pontszáma eggyel nő (`UPDATE ... SET wins = wins + 1 WHERE name = ?`), új játékos 1 ponttal kerül be (`INSERT`). Ha a szkriptet használod, a programod ezekkel az oszlopnevekkel dolgozzon.
