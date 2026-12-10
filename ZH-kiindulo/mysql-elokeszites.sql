-- MySQL / MariaDB előkészítése a ZH-hoz: adatbázis és felhasználó.
-- A táblát a programod hozza létre (CREATE TABLE IF NOT EXISTS ..., code first).
--
-- MIKOR KELL?
-- Csak ha MySQL-t használsz, és a szerver NEM a gyakorlaton használt
-- Docker-konténer (az az adatbázist és a felhasználót magától létrehozza),
-- hanem a MySQL Workbench-csel telepített MySQL-szerver vagy az XAMPP. Ott az
-- adatbázist és a felhasználót kézzel kell létrehozni: ezt teszi ez a szkript.
--
-- A táblát NEM hozza létre: az a programod dolga (code first), így a tábla
-- szerkezete a kóddal együtt változik, és a program bármelyik üres
-- adatbázison magától elindul. A program így kapcsolódik:
--   DriverManager.getConnection("jdbc:mysql://localhost:3306/progtech", "progtech", "progtech");
--
-- Egyszer kell lefuttatni, rendszergazdaként (root). Többször is lefuttatható,
-- a már elmentett adatokat nem törli.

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
--   CREATE: a programod maga hozza létre a tábláját (code first); a
--           CREATE TABLE IF NOT EXISTS akkor is ellenőrzi ezt a jogot, ha a
--           tábla már létezik.
-- Minden jog (GRANT ALL) nem kell, és kerülendő. Ha a programod mást is csinál
-- (pl. töröl), csak azt az egy jogot add hozzá, mind a négy címre, pl.:
--   GRANT DELETE ON progtech.* TO 'progtech'@'localhost';  (és '127.0.0.1', '::1', '%')
GRANT SELECT, INSERT, CREATE ON progtech.* TO 'progtech'@'localhost';
GRANT SELECT, INSERT, CREATE ON progtech.* TO 'progtech'@'127.0.0.1';
GRANT SELECT, INSERT, CREATE ON progtech.* TO 'progtech'@'::1';
GRANT SELECT, INSERT, CREATE ON progtech.* TO 'progtech'@'%';
