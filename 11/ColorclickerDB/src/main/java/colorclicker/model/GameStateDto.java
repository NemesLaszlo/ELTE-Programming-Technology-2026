package colorclicker.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Az aktuális játék PILLANATKÉPE, ahogy a NÉZET kapja: kimenő DTO
 * (ColorClickerModel.getState). Benne van minden, amit a felület kirajzol:
 * a tábla mérete, a mezők (szám és szín), az eltelt idő, a kattintások
 * száma, és hogy vége van-e a játéknak.
 *
 * Miért pillanatkép, és nem a Board? Egy éles alkalmazásban a nézet nem kap
 * a kezébe backend-objektumot (entitást): ha a Board-ot vagy a Field-et
 * kapná, hívhatná a módosító metódusait, és a felület a backend belső
 * szerkezetétől függne. A DTO viszont
 * - MÓDOSÍTHATATLAN: rekord, a mezők listája List.copyOf-fal készült
 *   (változtatni nem lehet, UnsupportedOperationException);
 * - MÉLY MÁSOLAT: a backend következő lépése nem írja át, és a nézet sem
 *   tud rajta keresztül a backendhez nyúlni;
 * - a belső osztályoktól FÜGGETLEN: a Board átírható, amíg a pillanatkép
 *   ugyanazt mutatja; és a nézet cserélhető, ugyanebből bármilyen felület
 *   (Swing, konzol, web) rajzolhat.
 *
 * Bemenet (kattintás, új játék) nem DTO-n jön, hanem parancsként, egyszerű
 * értékekkel: model.click(row, col), model.newGame(size).
 *
 * @param size a tábla mérete (sorok = oszlopok száma)
 * @param fields a mezők: fields.get(sor).get(oszlop); módosíthatatlan
 * @param clickCount az eddigi kattintások száma
 * @param elapsedMillis az eltelt idő ezredmásodpercben, a pillanatkép
 * idején
 * @param over igaz, ha minden mező színes: vége a játéknak
 */
public record GameStateDto(int size, List<List<FieldDto>> fields, int clickCount,
        long elapsedMillis, boolean over) {

    /**
     * A kompakt konstruktor mély, módosíthatatlan másolatot tesz el a
     * mezőkről: akkor is, ha a hívó (a backend) a saját listáját adja át.
     */
    public GameStateDto {
        List<List<FieldDto>> copy = new ArrayList<>();
        for (List<FieldDto> row : fields) {
            copy.add(List.copyOf(row));
        }
        fields = List.copyOf(copy);
    }

    /**
     * @param row sor
     * @param col oszlop
     * @return a mező pillanatképe
     * @throws IndexOutOfBoundsException ha a hely a táblán kívül van
     */
    public FieldDto field(int row, int col) {
        return fields.get(row).get(col);
    }

    /**
     * @param position a mező helye
     * @return a mező pillanatképe
     */
    public FieldDto field(Position position) {
        return field(position.row(), position.col());
    }

}
