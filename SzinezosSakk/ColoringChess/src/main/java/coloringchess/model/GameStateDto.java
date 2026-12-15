package coloringchess.model;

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
 * MEGVÁLTOZTATHATATLAN (immutable): a listák másolatok (List.copyOf), így a
 * nézet akkor sem tudná a játék állását "megpiszkálni", ha akarná – a
 * játékot csak a modell parancsaival (select, tick, newGame) lehet léptetni.
 *
 * Azt is a modell számolja ki, hová léphet a soron következő bástya
 * (legalMoves): a nézet ezeket a mezőket kiemeli, de a szabályt nem kell
 * ismernie.
 *
 * @param boardSize        a tábla mérete
 * @param cells            a mezők: cells.get(sor).get(oszlop)
 * @param whiteRook        a világos bástya helye
 * @param blackRook        a sötét bástya helye
 * @param current          a soron következő játékos
 * @param skipped          true, ha a másik játékos nem tudott lépni, ezért a
 *                         soron következő játékos újra lép
 * @param legalMoves      a soron következő bástya lehetséges célmezői (üres, ha vége a játéknak)
 * @param whiteCells       a világos játékos mezőinek száma
 * @param blackCells       a sötét játékos mezőinek száma
 * @param remainingSeconds a hátralévő játékidő másodpercben
 * @param over             true, ha a játék véget ért
 */
public record GameStateDto(BoardSize boardSize, List<List<CellState>> cells,
        Position whiteRook, Position blackRook, Player current, boolean skipped, List<Position> legalMoves,
        int whiteCells, int blackCells, int remainingSeconds, boolean over) {

    /**
     * Kompakt konstruktor: a kapott listákról mély, megváltoztathatatlan
     * másolatot készít, így a DTO tényleg pillanatkép marad.
     */
    public GameStateDto {
        List<List<CellState>> copy = new ArrayList<>();
        for (List<CellState> line : cells) {
            copy.add(List.copyOf(line));
        }
        cells = List.copyOf(copy);
        legalMoves = List.copyOf(legalMoves);
    }

    /**
     * @return a tábla oldalhossza
     */
    public int size() {
        return cells.size();
    }

    /**
     * @param row a sor indexe
     * @param col az oszlop indexe
     * @return a mező állapota
     */
    public CellState cellAt(int row, int col) {
        return cells.get(row).get(col);
    }

    /**
     * @param row a sor indexe
     * @param col az oszlop indexe
     * @return true, ha a soron következő bástya erre a mezőre léphet
     */
    public boolean isLegalMove(int row, int col) {
        return legalMoves.contains(new Position(row, col));
    }
}
