package diver.model;

/**
 * A négy irány a rácson. A dRow, dCol az elmozdulás egy lépésben
 * (a sor lefelé, az oszlop jobbra nő).
 *
 * A nézet a W/A/S/D billentyűket képezi le ezekre; a modell billentyűt nem
 * ismer. A cápák is egy irányba néznek és mennek.
 *
 * Publikus, mert a nézet ezzel küldi a parancsot (Game.move), és a
 * pillanatképben a cápák iránya is ilyen: egy változtathatatlan értéktípus
 * nyugodtan része lehet az API szerződésének. Az elmozdulás és a
 * megfordulás (getDRow, getDCol, opposite) viszont a mozgás szabálya,
 * ezért csomagszintű.
 */
public enum Direction {
    UP(-1, 0),
    DOWN(1, 0),
    LEFT(0, -1),
    RIGHT(0, 1);

    private final int dRow;
    private final int dCol;

    Direction(int dRow, int dCol) {
        this.dRow = dRow;
        this.dCol = dCol;
    }

    int getDRow() {
        return dRow;
    }

    int getDCol() {
        return dCol;
    }

    /**
     * @return az ellentétes irány (a cápa ebbe fordul, ha falba ütközik)
     */
    Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }

}
