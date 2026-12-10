package flood.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A játék MODELLJE: a tábla, a lépésszám és a győzelem felismerése.
 *
 * Semmit nem tud a felületről, nem használ Swing / AWT osztályt. A nézet a
 * parancsaival (select, newGame) lépteti a játékot, és a lekérdezőivel
 * (colorAt, getSteps …) olvassa az állapotát. Változás után értesíti a
 * feliratkozókat (GameListener), így a nézetnek nem kell találgatnia,
 * mikor rajzoljon újra.
 */
public final class GameModel {

    /** Ennyi szín van a játékban; a nézet ennyi színt rendel hozzájuk. */
    public static final int COLOR_COUNT = Board.COLOR_COUNT;

    /** A véletlenszám-generátor (a tábla sorsolásához). */
    private final Random random = new Random();
    /** A feliratkozók, akiket minden változásról értesítünk. */
    private final List<GameListener> listeners = new ArrayList<>();

    /** Az aktuális tábla. */
    private Board board;
    /** Az aktuális tábla mérete (az új játékhoz és az állapotsorhoz kell). */
    private BoardSize boardSize;
    /** A játékos eddigi lépései. */
    private int steps;
    /** true, ha a tábla egyszínű lett: a játékos nyert, már nem lehet lépni. */
    private boolean over;

    /**
     * Új modell, rögtön egy 10×10-es játékkal.
     */
    public GameModel() {
        newGame(BoardSize.MEDIUM);
    }

    /**
     * Feliratkozás a modell eseményeire.
     *
     * @param listener a feliratkozó (nálunk a GameWindow)
     */
    public void addListener(GameListener listener) {
        listeners.add(listener);
    }

    /**
     * Új játékot kezd a megadott méretű, véletlen színezésű (de nem
     * egyszínű) táblával. A lépésszám nulláról indul.
     *
     * @param size a tábla mérete
     */
    public void newGame(BoardSize size) {
        boardSize = size;
        board = Board.random(size.getN(), random);
        steps = 0;
        over = false;
        fireGameChanged();
    }

    /**
     * A játékos a (row, col) mezőre kattint: az elárasztott terület a mező
     * színét kapja. Ha a mező színe megegyezik a terület színével, nem
     * történik semmi, és ez nem számít lépésnek. Ha a játék már véget ért,
     * szintén nem történik semmi.
     *
     * @param row a sor indexe
     * @param col az oszlop indexe
     */
    public void select(int row, int col) {
        if (over) {
            return;
        }
        if (!board.flood(board.colorAt(row, col))) {
            return;
        }
        steps++;
        fireGameChanged();
        if (board.isUniform()) {
            over = true;
            for (GameListener listener : listeners) {
                listener.gameWon(steps);
            }
        }
    }

    /**
     * @return az aktuális tábla mérete
     */
    public BoardSize getBoardSize() {
        return boardSize;
    }

    /**
     * @return a tábla oldalhossza
     */
    public int getSize() {
        return board.getSize();
    }

    /**
     * @param row a sor indexe
     * @param col az oszlop indexe
     * @return a mező színe (0..COLOR_COUNT-1)
     */
    public int colorAt(int row, int col) {
        return board.colorAt(row, col);
    }

    /**
     * @return a játékos eddigi lépéseinek száma
     */
    public int getSteps() {
        return steps;
    }

    /**
     * @return az elárasztott terület mezőinek száma
     */
    public int getFlooded() {
        return board.regionSize();
    }

    private void fireGameChanged() {
        for (GameListener listener : listeners) {
            listener.gameChanged();
        }
    }
}
