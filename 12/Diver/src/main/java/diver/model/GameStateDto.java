package diver.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A játék állapota, ahogy a NÉZET kapja: egy pillanatkép (snapshot) DTO,
 * amit a Game.getState() állít össze. A nézet (DiverGUI, GamePanel) CSAK
 * ebből rajzol és ír: nem lát Level-t, Shark-ot, a Game belső tömbjeit.
 *
 * Miért pillanatkép, és nem a Game getterei, vagy a belső objektumok?
 * - Ez a backend és a frontend közti "szerződés": ha a modell belül
 *   átalakul (pl. a cápák más osztályba kerülnek, a pálya más szerkezetben
 *   tárolódik), elég a getState-et igazítani, a nézethez nem kell nyúlni.
 *   Egy másik felület (konzol, web, egy hálózati kliens) ugyanezt kapná.
 * - VÁLTOZHATATLAN (immutable): a rekord mezői finalok, a listák
 *   másolatok és nem módosíthatók (List.copyOf), a Position, a Tile és a
 *   Direction maguk is változhatatlanok. A nézet tehát semmilyen módon nem
 *   tudja elrontani a backend állapotát: nem vehet el egy gyöngyöt, nem
 *   tolhat arrébb egy cápát. Ha a backend közben továbblép (tick), a már
 *   kiadott pillanatkép nem változik meg a nézet "keze alatt".
 * - A nézetnek nem kell szabályt tudnia: a cápák látóterét (vision) is a
 *   backend számolja ki és adja át mezőlistaként, így a nézet csak
 *   kirajzolja, nem ismétli meg a Shark szabályát.
 *
 * A Position rekord, értékosztály (két mezője, nincs állapota, nem
 * változtatható), ezért nyugodtan része lehet a DTO-nak: nem "belső
 * entitás", hanem egy egyszerű érték, mint egy int-pár. Ugyanígy a Tile és a
 * Direction enum: konstansok, nem módosíthatók.
 *
 * @param tiles a pálya mezői soronként (a felvett gyöngy helyén víz);
 * nem módosítható
 * @param diver a búvár helye
 * @param sharks a cápák; nem módosítható
 * @param levelNumber az aktuális pálya sorszáma, 1-től
 * @param levelCount a pályák száma
 * @param pearlsLeft a pályán még fel nem vett gyöngyök száma
 * @param lives a hátralévő életek
 * @param score az eddig felvett gyöngyök száma, minden pályán együtt
 * @param elapsedMillis a játék kezdete óta eltelt idő ezredmásodpercben
 * @param over vége-e a játéknak
 */
public record GameStateDto(
        List<List<Tile>> tiles,
        Position diver,
        List<SharkDto> sharks,
        int levelNumber,
        int levelCount,
        int pearlsLeft,
        int lives,
        int score,
        long elapsedMillis,
        boolean over) {

    /**
     * Mély másolat: a külső lista és minden sora is nem módosítható
     * másolat lesz. Így akkor sem lehet "belülről" módosítani a
     * pillanatképet, ha valaki módosítható listát adott át.
     */
    public GameStateDto {
        List<List<Tile>> rows = new ArrayList<>();
        for (List<Tile> row : tiles) {
            rows.add(List.copyOf(row));
        }
        tiles = List.copyOf(rows);
        sharks = List.copyOf(sharks);
    }

    /**
     * @return a pálya sorainak száma
     */
    public int rows() {
        return tiles.size();
    }

    /**
     * @return a pálya oszlopainak száma
     */
    public int cols() {
        return tiles.get(0).size();
    }

    /**
     * @param position egy mező a pályán
     * @return a mező fajtája
     */
    public Tile tileAt(Position position) {
        return tiles.get(position.row()).get(position.col());
    }

    /**
     * Egy cápa, ahogy a nézet kapja: a helye, az iránya és a látótere.
     *
     * @param position a cápa helye
     * @param direction amerre néz és úszik
     * @param vision a mezők, amiket a cápa maga előtt lát (a saját mezőjén
     * kívül), a backend szabálya szerint (Shark.visibleCells); nem
     * módosítható
     */
    public record SharkDto(Position position, Direction direction, List<Position> vision) {

        public SharkDto {
            vision = List.copyOf(vision);
        }

    }

}
