-- MySQL / MariaDB előkészítése a ZH-hoz: adatbázis, felhasználó és tábla.
--
-- MIÉRT VAN EZ A SZKRIPT, ÉS MIÉRT NEM EZ AZ AJÁNLOTT?
-- A jó gyakorlat a code first megközelítés: a program maga hozza létre a
-- tábláját (CREATE TABLE IF NOT EXISTS ...), az adatbázist és a felhasználót
-- pedig a szerver beállítása adja (a Docker-konténernél a környezeti változók).
-- Így a program bármelyik üres adatbázison magától elindul, a tábla szerkezete
-- a kóddal együtt változik, és nincs külön kézi lépés, amit el lehet felejteni.
-- ZH-körülmények között viszont kevés az idő, és nem mindenkinek van Dockere:
-- a MySQL Workbench-csel vagy XAMPP-pal telepített szerveren az adatbázist és a
-- felhasználót amúgy is kézzel kellene létrehozni. Ezért itt kivételesen ez az
-- út is rendben van: ez a szkript mindent létrehoz, a programnak csak
-- kapcsolódnia kell, nem kell ellenőriznie vagy létrehoznia semmit:
--   DriverManager.getConnection("jdbc:mysql://localhost:3306/progtech", "progtech", "progtech");
-- Valós projektben ne így csináld.
--
-- Egyszer kell lefuttatni, rendszergazdaként (root). Többször is lefuttatható,
-- a már elmentett eredményeket nem törli.

CREATE DATABASE IF NOT EXISTS progtech;

-- A felhasználó minden olyan címre, ahonnan a saját gépeden futó program
-- kapcsolódhat. A konkrét címek (localhost, 127.0.0.1, ::1) azért kellenek,
-- mert az XAMPP-ban lehet névtelen felhasználó is, és az ezeken a címeken
-- megelőzné a '%'-ot.
CREATE USER IF NOT EXISTS 'progtech'@'localhost' IDENTIFIED BY 'progtech';
CREATE USER IF NOT EXISTS 'progtech'@'127.0.0.1' IDENTIFIED BY 'progtech';
CREATE USER IF NOT EXISTS 'progtech'@'::1' IDENTIFIED BY 'progtech';
CREATE USER IF NOT EXISTS 'progtech'@'%' IDENTIFIED BY 'progtech';

-- Legszűkebb jogosultság: csak az, amire a programnak tényleg szüksége van.
--   SELECT: a toplista lekérdezése
--   INSERT: az eredmény mentése
--   CREATE: ha a programod mégis maga hozza létre a táblát (code first); a
--           CREATE TABLE IF NOT EXISTS akkor is ellenőrzi ezt a jogot, ha a
--           tábla már létezik. Ha a programod nem hoz létre táblát, nélküle is megy.
-- Minden jog (GRANT ALL) nem kell, és kerülendő. Ha a programod mást is csinál
-- (pl. töröl), csak azt az egy jogot add hozzá, mind a négy címre, pl.:
--   GRANT DELETE ON progtech.* TO 'progtech'@'localhost';  (és '127.0.0.1', '::1', '%')
GRANT SELECT, INSERT, CREATE ON progtech.* TO 'progtech'@'localhost';
GRANT SELECT, INSERT, CREATE ON progtech.* TO 'progtech'@'127.0.0.1';
GRANT SELECT, INSERT, CREATE ON progtech.* TO 'progtech'@'::1';
GRANT SELECT, INSERT, CREATE ON progtech.* TO 'progtech'@'%';

-- Az eredmények táblája. A Jeles szint oszlopa (seconds) üresen (NULL)
-- maradhat, amíg a programod nem tölti ki.
CREATE TABLE IF NOT EXISTS progtech.flood_scores (
    id         INT         AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(30) NOT NULL CHECK (CHAR_LENGTH(name) BETWEEN 1 AND 30),  -- a játékos neve
    board_size INT         NOT NULL CHECK (board_size IN (6, 10, 14)),          -- a tábla mérete
    steps      INT         NOT NULL CHECK (steps >= 0),                         -- a lépések száma
    seconds    INT         NULL     CHECK (seconds >= 0),                       -- a játékidő másodpercben (Jeles)
    played_at  DATETIME    NOT NULL                                             -- a játék időpontja
);
