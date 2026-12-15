package coloringchess.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A játék MODELLJE: a tábla és a játékmenet (ki következik, a játék vége,
 * győztes).
 *
 * Semmit nem tud a felületről, nem használ Swinget: a nézet a lekérdező
 * metódusaival (cellAt, rookOf, getCurrent …) kérdezi az állapotot, és a
 * select / newGame parancsokkal lépteti a játékot. Változás után értesíti a
 * feliratkozókat (GameListener).
 */
public final class GameModel {

    /** A feliratkozók, akiket minden változásról értesítünk. */
    private final List<GameListener> listeners = new ArrayList<>();

    /** Az aktuális tábla. */
    private Board board;
    /** Az aktuális tábla mérete (az új játékhoz és a nézetnek kell). */
    private BoardSize boardSize;
    /** A soron következő játékos. */
    private Player current;
    /** true, ha a játék véget ért (győzelem vagy döntetlen): ekkor már nem lehet lépni. */
    private boolean over;

    /**
     * Modell rögtön egy 8×8-as játékkal.
     */
    public GameModel() {
        newGame(BoardSize.LARGE);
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
     * Új játékot kezd a megadott méretű, színezetlen táblával. A világos
     * kezd.
     *
     * @param size a tábla mérete
     */
    public void newGame(BoardSize size) {
        boardSize = size;
        board = new Board(size.getN());
        current = Player.WHITE;
        over = false;
        fireGameChanged();
    }

    /**
     * A soron következő játékos a bástyájával a (row, col) mezőre lép. Ha a
     * lépés nem szabályos (nem egy sorban vagy oszlopban van, vagy a másik
     * bástya van az úton), vagy a játék már véget ért, nem történik semmi.
     *
     * Szabályos lépés után a megtett út a játékos színét kapja. Ha minden
     * mező színt kapott, vége a játéknak; különben a másik játékos
     * következik.
     *
     * @param row a célmező sora
     * @param col a célmező oszlopa
     */
    public void select(int row, int col) {
        if (!isLegalMove(row, col)) {
            return;
        }
        board.move(current, row, col);
        if (board.isFull()) {
            finish();
        } else {
            current = current.other();
            fireGameChanged();
        }
    }

    // ------------------------------------------------------------------
    // Lekérdezők a nézetnek
    // ------------------------------------------------------------------

    /**
     * @return az aktuális tábla mérete
     */
    public BoardSize getBoardSize() {
        return boardSize;
    }

    /**
     * @param row a sor indexe
     * @param col az oszlop indexe
     * @return a mező állapota
     */
    public CellState cellAt(int row, int col) {
        return board.cellAt(row, col);
    }

    /**
     * @param player a játékos
     * @return a játékos bástyájának helye
     */
    public Position rookOf(Player player) {
        return board.rookOf(player);
    }

    /**
     * @return a soron következő játékos
     */
    public Player getCurrent() {
        return current;
    }

    /**
     * @return true, ha a játék véget ért
     */
    public boolean isOver() {
        return over;
    }

    /**
     * @param row a sor indexe
     * @param col az oszlop indexe
     * @return true, ha a soron következő bástya erre a mezőre léphet (a
     *         nézet ezeket a mezőket kiemeli)
     */
    public boolean isLegalMove(int row, int col) {
        return !over && board.legalMoves(current).contains(new Position(row, col));
    }

    /**
     * @param player a játékos
     * @return a játékos által színezett mezők száma
     */
    public int cellsOf(Player player) {
        return board.count(player.cellState());
    }

    /**
     * A játék vége: a több mezőt színező játékos nyer, egyenlőségnél
     * döntetlen.
     */
    private void finish() {
        over = true;
        int white = cellsOf(Player.WHITE);
        int black = cellsOf(Player.BLACK);
        fireGameChanged();
        for (GameListener listener : listeners) {
            if (white > black) {
                listener.gameWon(Player.WHITE, white, black);
            } else if (black > white) {
                listener.gameWon(Player.BLACK, white, black);
            } else {
                listener.gameDrawn(white, black);
            }
        }
    }

    private void fireGameChanged() {
        for (GameListener listener : listeners) {
            listener.gameChanged();
        }
    }
}
