package dodger.model;

import java.util.List;

/**
 * A játék állapota, ahogy a FELÜLET kapja: egy változtathatatlan
 * PILLANATKÉP (snapshot) DTO-ként, amit a Game.getState() készít. A nézet
 * ebből rajzol (GamePanel) és ebből írja ki az állapotsort (DodgerGUI);
 * a modell objektumait (Ship, FallingObject) nem látja.
 *
 * Miért nem adjuk oda a modell objektumait? Mert azok a backend belső
 * állapota: ha a nézet referenciát kapna rájuk, át is írhatná őket, és a
 * modell változása (új mező, más ábrázolás) a nézetet is érintené. A DTO a
 * "szerződés" a két réteg között, mint a HighScoreDto a ranglistánál: a
 * backend a parancsokat (press, release, tick, newGame, saveScore) kapja,
 * és DTO-kat ad ki (GameStateDto, HighScoreDto). Így a Swing-felület
 * lecserélhető (konzol, web), a backend nem változik.
 *
 * Változtathatatlan: rekordok, és a lista másolat (List.copyOf), ami nem
 * módosítható. A pillanatkép a készítése utáni ütemekben sem változik; a
 * nézet minden rajzoláskor újat kér. Ütemenként néhány tucat kis objektum
 * másolása egy ilyen játékban elhanyagolható költség.
 *
 * @param ship a hajó
 * @param objects a hulló tárgyak (aszteroidák, csillagok), nem módosítható
 * @param score a pontszám
 * @param lives a megmaradt életek
 * @param elapsedMillis a játék kezdete óta eltelt idő ezredmásodpercben
 * @param over vége van-e a játéknak
 */
public record GameStateDto(SpriteDto ship, List<SpriteDto> objects, int score, int lives,
        long elapsedMillis, boolean over) {

    /**
     * A kompakt konstruktor másolatot készít a listáról: akkor sem változik a
     * DTO, ha a hívó később módosítja az átadott listát.
     */
    public GameStateDto {
        objects = List.copyOf(objects);
    }

    /**
     * Mi látszik a játéktéren. A nézet ez alapján dönti el, milyen alakzatot
     * rajzol; a modell saját típusai (FallingObject.Kind) belül maradnak.
     */
    public enum Kind {
        SHIP, ASTEROID, STAR
    }

    /**
     * Egy alakzat a játéktéren: a fajtája és a befoglaló téglalapja,
     * képpontban.
     *
     * @param kind mi ez
     * @param x a bal felső sarok x koordinátája
     * @param y a bal felső sarok y koordinátája
     * @param width a szélesség
     * @param height a magasság
     */
    public record SpriteDto(Kind kind, int x, int y, int width, int height) {
    }

}
