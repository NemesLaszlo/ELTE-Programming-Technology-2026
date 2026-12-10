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
     * Megváltozott a játék állapota (új játék, lépés, eltelt egy másodperc),
     * a nézetnek újra kell rajzolnia a táblát és az állapotsort.
     */
    void gameChanged();

    /**
     * Az egész tábla egyszínű lett: a játékos nyert. Ezután a modell már nem
     * fogad el lépést és nem számolja tovább az időt.
     *
     * @param steps   a játékos lépéseinek száma
     * @param seconds a játék kezdete óta eltelt másodpercek
     */
    void gameWon(int steps, int seconds);

    /**
     * Elfogytak a lépések, és a tábla nem lett egyszínű: a játékos vesztett.
     * Ezután a modell már nem fogad el lépést és nem számolja tovább az időt.
     *
     * @param steps   a játékos lépéseinek száma (a lépéskorlát)
     * @param seconds a játék kezdete óta eltelt másodpercek
     */
    void gameLost(int steps, int seconds);

    /**
     * Festékcsepp hullott: a gép átfestette a (row, col) mezőt.
     * Alapértelmezésben nem csinál semmit, így aki nem kíváncsi rá, annak
     * nem kell megvalósítania.
     *
     * @param row az átfestett mező sora
     * @param col az átfestett mező oszlopa
     */
    default void paintDropped(int row, int col) {
    }
}
