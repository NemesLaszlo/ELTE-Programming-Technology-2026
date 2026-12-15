package coloringchess.model;

/**
 * A modell eseményeire feliratkozók felülete (observer minta).
 *
 * A modell nem tudja, ki figyeli – csak ezt a felületet ismeri. Így a modell
 * nem függ a nézettől, a nézet viszont értesül minden változásról. (Ugyanaz a
 * minta, mint a Swing ActionListener-e.)
 */
public interface GameListener {

    /**
     * Megváltozott a játék állapota (új játék, lépés, eltelt egy másodperc),
     * a nézetnek újra kell rajzolnia a táblát és az állapotsort.
     */
    void gameChanged();

    /**
     * Minden mező színt kapott, és az egyik játékosnak több mezője van: ő
     * nyert. Ezután a modell már nem fogad el lépést, és nem méri tovább az
     * időt.
     *
     * @param winner     a győztes
     * @param whiteCells a világos játékos mezőinek száma
     * @param blackCells a sötét játékos mezőinek száma
     */
    void gameWon(Player winner, int whiteCells, int blackCells);

    /**
     * Minden mező színt kapott, és a két játékosnak ugyanannyi mezője van:
     * döntetlen. Ezután a modell már nem fogad el lépést.
     *
     * @param whiteCells a világos játékos mezőinek száma
     * @param blackCells a sötét játékos mezőinek száma (ugyanannyi)
     */
    void gameDrawn(int whiteCells, int blackCells);

    /**
     * Lejárt a játékidő, mielőtt minden mező színt kapott volna. Ezután a
     * modell már nem fogad el lépést; győztes nincs.
     */
    void timeUp();
}
