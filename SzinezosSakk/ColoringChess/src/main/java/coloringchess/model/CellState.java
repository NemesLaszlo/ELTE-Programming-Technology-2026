package coloringchess.model;

/**
 * Egy mező állapota.
 *
 * A modell csak azt tudja, KIÉ a mező; hogy ez a képernyőn milyen szín, az a
 * nézet dolga (BoardView). Így a modell nem használ java.awt.Color-t.
 */
public enum CellState {

    /** Még színezetlen mező: ilyen a tábla a játék kezdetén. */
    EMPTY,
    /** A világos játékos színezte. */
    WHITE,
    /** A sötét játékos színezte. */
    BLACK,
    /** Blokkolt mező: rá lépni és rajta áthaladni sem lehet, színt sem kap. */
    BLOCKED
}
