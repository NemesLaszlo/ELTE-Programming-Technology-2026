package flood.model;

/**
 * A választható táblaméretek, mindegyikhez a megengedett lépések számával.
 *
 * Azért enum, és nem sima int, mert így nem lehet véletlenül "rossz" méretet
 * (pl. 7-et vagy -1-et) átadni a modellnek: csak ez a három érték létezik.
 * A lépéskorlát a mérethez tartozik, ezért itt van, nem külön táblázatban.
 */
public enum BoardSize {

    SMALL(6, 15),
    MEDIUM(10, 25),
    LARGE(14, 35);

    /** A tábla oldalhossza: n × n mező. */
    private final int n;
    /** Legfeljebb ennyi lépésből kell elárasztani a táblát. */
    private final int moveLimit;

    BoardSize(int n, int moveLimit) {
        this.n = n;
        this.moveLimit = moveLimit;
    }

    /**
     * @return a tábla oldalhossza (6, 10 vagy 14)
     */
    public int getN() {
        return n;
    }

    /**
     * @return a megengedett lépések száma
     */
    public int getMoveLimit() {
        return moveLimit;
    }

    /**
     * A menüben és a toplistán ez a felirat jelenik meg, pl. "10x10".
     */
    @Override
    public String toString() {
        return n + "x" + n;
    }
}
