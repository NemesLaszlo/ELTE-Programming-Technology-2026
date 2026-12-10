package flood.model;

/**
 * A modell eseményeire feliratkozók felülete (observer minta).
 *
 * A modell nem tudja, ki figyeli – csak ezt a felületet ismeri. Így a modell
 * nem függ a nézettől, a nézet viszont értesül minden változásról. (Ugyanaz a
 * minta, mint a Swing ActionListener-e.)
 */
public interface GameListener {

    /**
     * Megváltozott a játék állapota (új játék, lépés), a nézetnek újra kell
     * rajzolnia a táblát és az állapotsort.
     */
    void gameChanged();

    /**
     * Az egész tábla egyszínű lett: a játékos nyert. Ezután a modell már nem
     * fogad el lépést.
     *
     * @param steps a játékos lépéseinek száma
     */
    void gameWon(int steps);
}
