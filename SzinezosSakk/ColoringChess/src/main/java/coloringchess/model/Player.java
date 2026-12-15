package coloringchess.model;

/**
 * A két játékos: a világos (fehér) és a sötét (fekete) bástya gazdája.
 *
 * Mindkettőnek egy bástyája van, és a bástya által bejárt mezők a játékos
 * színét kapják (cellState). A sakkhoz hasonlóan a világos kezd.
 */
public enum Player {

    WHITE("White", CellState.WHITE),
    BLACK("Black", CellState.BLACK);

    /** A felületen megjelenő név. */
    private final String label;
    /** A játékos által színezett mezők állapota. */
    private final CellState cellState;

    Player(String label, CellState cellState) {
        this.label = label;
        this.cellState = cellState;
    }

    /**
     * @return a másik játékos
     */
    public Player other() {
        return this == WHITE ? BLACK : WHITE;
    }

    /**
     * @return a játékos színével színezett mező állapota
     */
    public CellState cellState() {
        return cellState;
    }

    /**
     * A felületen ez a név jelenik meg ("White" vagy "Black").
     */
    @Override
    public String toString() {
        return label;
    }
}
