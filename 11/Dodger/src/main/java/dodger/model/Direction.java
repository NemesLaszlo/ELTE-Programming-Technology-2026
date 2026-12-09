package dodger.model;

/**
 * A négy irány, amerre az űrhajó mozoghat. A dx, dy az irány egységvektora:
 * a hajó egy lépésben SPEED × (dx, dy)-nal mozdul el.
 *
 * A nézet a W/A/S/D billentyűket képezi le ezekre az irányokra; a modell
 * csak irányokat ismer, billentyűket nem.
 *
 * Publikus, mert a nézet ezzel küldi a parancsot (Game.press / release): egy
 * változtathatatlan értéktípus nyugodtan része lehet az API szerződésének.
 * Az elmozdulás (getDx, getDy) viszont a mozgás szabályához tartozik, ezért
 * csomagszintű: a nézetnek nem kell, csak a modellnek.
 */
public enum Direction {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    private final int dx;
    private final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    int getDx() {
        return dx;
    }

    int getDy() {
        return dy;
    }

}
