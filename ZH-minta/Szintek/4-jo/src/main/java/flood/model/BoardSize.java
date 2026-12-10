package flood.model;

/**
 * A választható táblaméretek.
 *
 * Azért enum, és nem sima int, mert így nem lehet véletlenül "rossz" méretet
 * (pl. 7-et vagy -1-et) átadni a modellnek: csak ez a három érték létezik.
 */
public enum BoardSize {

    SMALL(6),
    MEDIUM(10),
    LARGE(14);

    /** A tábla oldalhossza: n × n mező. */
    private final int n;

    BoardSize(int n) {
        this.n = n;
    }

    /**
     * @return a tábla oldalhossza (6, 10 vagy 14)
     */
    public int getN() {
        return n;
    }

    /**
     * A menüben és a toplistán ez a felirat jelenik meg, pl. "10x10".
     */
    @Override
    public String toString() {
        return n + "x" + n;
    }
}
