package diver.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Egy cápa: a helye és az iránya. Egy vonal mentén járőrözik (vízszintesen
 * vagy függőlegesen): megy, amíg sziklába vagy a pálya szélébe nem ütközik,
 * akkor megfordul. A Game mozgatja (patrol) és kérdezi, lát-e valamit
 * (sees): a cápa maga nem ismeri a pályát.
 *
 * Csomagszintű osztály: a backend belső entitása (változtatható állapota
 * van). A nézet nem látja; a cápákról a GameStateDto.SharkDto
 * pillanatképet kapja, a látótérrel együtt (visibleCells).
 */
final class Shark {

    /** Ennyi mezőre lát előre; a saját mezőjét is "látja". */
    static final int VISION = 1;

    private Position position;
    private Direction direction;

    Shark(Position position, Direction direction) {
        this.position = position;
        this.direction = direction;
    }

    /**
     * Egy lépés az irányba, ha a következő mező szabad; különben megfordul,
     * és ebben az ütemben nem lép.
     *
     * @param level a pálya (hol van szikla, hol a széle)
     */
    void patrol(Level level) {
        Position next = position.step(direction);
        if (level.contains(next) && level.getTile(next).isPassable()) {
            position = next;
        } else {
            direction = direction.opposite();
        }
    }

    /**
     * Látja-e a cápa a megadott mezőt: a saját mezője, vagy az előtte lévő
     * legfeljebb VISION mező az irányában; szikla mögé nem lát.
     *
     * @param target a vizsgált mező (a búvár helye)
     * @param level a pálya
     * @return igaz, ha a mező a cápa látóterében van
     */
    boolean sees(Position target, Level level) {
        return position.equals(target) || visibleCells(level).contains(target);
    }

    /**
     * A mezők, amiket a cápa maga előtt lát: az irányában legfeljebb VISION
     * mező, a pályán belül; sziklánál a nézés megáll. A saját mezője nincs
     * benne. A sees ezt használja, és a Game ezt adja a nézetnek
     * (GameStateDto.SharkDto.vision): így a szabály egyetlen helyen van, a
     * nézet csak kirajzolja.
     *
     * @param level a pálya
     * @return a látott mezők, a cápától távolodva
     */
    List<Position> visibleCells(Level level) {
        List<Position> cells = new ArrayList<>();
        Position ahead = position;
        for (int distance = 1; distance <= VISION; distance++) {
            ahead = ahead.step(direction);
            if (!level.contains(ahead) || !level.getTile(ahead).isPassable()) {
                break;                      // szikla vagy a pálya széle: nem lát tovább
            }
            cells.add(ahead);
        }
        return cells;
    }

    Position getPosition() {
        return position;
    }

    Direction getDirection() {
        return direction;
    }

}
