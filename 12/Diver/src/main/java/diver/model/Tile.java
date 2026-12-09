package diver.model;

/**
 * Egy mező fajtája a pályán. A pályafájlban egy karakter jelöli; a búvár,
 * a cápák kezdőhelyét jelölő D, H, V karakterek nem mezőfajták (alattuk
 * víz van), azokat a Level külön tárolja.
 *
 * Publikus, mert a pillanatkép (GameStateDto) mezői ilyenek: egy
 * változtathatatlan értéktípus nyugodtan része lehet az API szerződésének.
 * A pályafájl jele (getSymbol) és a járhatóság (isPassable) viszont a
 * backend belügye (beolvasás, szabály), ezért csomagszintű.
 */
public enum Tile {
    /** Szikla: nem lehet rálépni, a cápa nem lát át rajta. */
    ROCK('#'),
    /** Víz: szabad mező. */
    WATER('.'),
    /** Gyöngy: szabad mező, a búvár felveszi, ha rálép; utána víz. */
    PEARL('P');

    private final char symbol;

    Tile(char symbol) {
        this.symbol = symbol;
    }

    char getSymbol() {
        return symbol;
    }

    /**
     * @return igaz, ha a búvár és a cápák ráléphetnek
     */
    boolean isPassable() {
        return this != ROCK;
    }

}
