package flood.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A játék állapota, ahogy a NÉZET kapja: DTO, egy pillanatkép
 * (GameModel.getState()). A nézet CSAK ebből rajzol: a táblát (Board) és a
 * modell többi belső objektumát nem látja.
 *
 * Miért pillanatkép, és miért nem a modell gettereit hívja a nézet? Ez a
 * frontend és a backend közötti szerződés, mint egy webes alkalmazásban a
 * JSON-válasz: a backend belseje (milyen osztályokban, hogyan tárolja a
 * táblát) szabadon változhat, amíg ugyanezt a DTO-t adja. A DTO
 * MEGVÁLTOZTATHATATLAN (immutable): a színek listája másolat (List.copyOf),
 * így a nézet akkor sem tudná a játék állását "megpiszkálni", ha akarná – a
 * játékot csak a modell parancsaival (select, tick, newGame) lehet léptetni.
 *
 * @param boardSize      a tábla mérete (benne a lépéskorlát)
 * @param colors         a színek: colors.get(sor).get(oszlop), 0..COLOR_COUNT-1
 * @param steps          a játékos eddigi lépései
 * @param elapsedSeconds a játék kezdete óta eltelt másodpercek
 * @param flooded        az elárasztott terület mezőinek száma
 * @param over           true, ha a játék véget ért (győzelem vagy vereség)
 */
public record GameStateDto(BoardSize boardSize, List<List<Integer>> colors,
        int steps, int elapsedSeconds, int flooded, boolean over) {

    /**
     * Kompakt konstruktor: a kapott listákról mély, megváltoztathatatlan
     * másolatot készít, így a DTO tényleg pillanatkép marad.
     */
    public GameStateDto {
        List<List<Integer>> copy = new ArrayList<>();
        for (List<Integer> line : colors) {
            copy.add(List.copyOf(line));
        }
        colors = List.copyOf(copy);
    }

    /**
     * @return a tábla oldalhossza
     */
    public int size() {
        return colors.size();
    }

    /**
     * @param row a sor indexe
     * @param col az oszlop indexe
     * @return a mező színe (0..COLOR_COUNT-1)
     */
    public int colorAt(int row, int col) {
        return colors.get(row).get(col);
    }

    /**
     * @return a megengedett lépések száma ezen a táblán
     */
    public int moveLimit() {
        return boardSize.getMoveLimit();
    }
}
