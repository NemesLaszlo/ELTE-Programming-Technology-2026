package coloringchess.model;

/**
 * A választható táblaméretek.
 *
 * Azért enum, és nem sima int, mert így nem lehet véletlenül "rossz" méretet
 * (pl. 5-öt vagy -1-et) átadni a modellnek: csak ez a három érték létezik.
 */
public enum BoardSize {

    SMALL(4),
    MEDIUM(6),
    LARGE(8);

    /** A tábla oldalhossza: n × n mező. */
    private final int n;

    BoardSize(int n) {
        this.n = n;
    }

    /**
     * @return a tábla oldalhossza (4, 6 vagy 8)
     */
    public int getN() {
        return n;
    }

    /**
     * A menüben ez a felirat jelenik meg, pl. "8x8".
     */
    @Override
    public String toString() {
        return n + "x" + n;
    }
}
