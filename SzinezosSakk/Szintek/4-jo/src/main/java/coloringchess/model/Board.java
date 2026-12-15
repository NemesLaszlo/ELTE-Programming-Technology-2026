package coloringchess.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A játéktábla: n × n mező, és rajta a két bástya.
 *
 * A világos bástya a bal alsó, a sötét a jobb felső sarokból indul (két
 * átellenes sarok, mint a sakkban az a1 és a h8). A kezdőmezőjük már a
 * gazdájuk színét kapja, a többi mező színezetlen.
 *
 * Csak a tábla szabályait tudja (hova léphet egy bástya, mit színez a lépés,
 * hány mező kié), a játékmenetről (ki következik, győzelem) nem tud – az a
 * GameModel dolga. A backend belső osztálya, ezért csomagszintű: a nézet nem
 * is látja.
 */
class Board {

    /** A négy irány, amerre a bástya léphet: fel, le, balra, jobbra. */
    private static final int[][] DIRECTIONS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    /** A tábla oldalhossza. */
    private final int size;
    /** A mezők állapota: cells[sor][oszlop]. */
    private final CellState[][] cells;
    /** A bástyák helye játékosonként. */
    private final Map<Player, Position> rooks = new EnumMap<>(Player.class);

    /**
     * Színezetlen tábla a két bástyával a kezdőhelyükön.
     *
     * @param size a tábla oldalhossza
     */
    Board(int size) {
        this.size = size;
        this.cells = new CellState[size][size];
        for (CellState[] line : cells) {
            Arrays.fill(line, CellState.EMPTY);
        }
        place(Player.WHITE, new Position(size - 1, 0));
        place(Player.BLACK, new Position(0, size - 1));
    }

    /**
     * @return a tábla oldalhossza
     */
    int getSize() {
        return size;
    }

    /**
     * @param row a sor indexe (0..size-1)
     * @param col az oszlop indexe (0..size-1)
     * @return a mező állapota
     */
    CellState cellAt(int row, int col) {
        checkInside(row, col);
        return cells[row][col];
    }

    /**
     * @param player a játékos
     * @return a játékos bástyájának helye
     */
    Position rookOf(Player player) {
        return rooks.get(player);
    }

    /**
     * A játékos bástyájának lehetséges lépései: vízszintesen és
     * függőlegesen, a tábla széléig vagy a másik bástyáig (rá lépni nem
     * lehet, és a sakkhoz hasonlóan át sem ugorhatja). Egy irányban tehát
     * addig megyünk, amíg szabad mezőt találunk.
     *
     * @param player a játékos
     * @return a mezők, ahová a bástyája léphet
     */
    List<Position> legalMoves(Player player) {
        Position from = rooks.get(player);
        Position other = rooks.get(player.other());
        List<Position> moves = new ArrayList<>();
        for (int[] d : DIRECTIONS) {
            int row = from.row() + d[0];
            int col = from.col() + d[1];
            while (isInside(row, col) && !other.equals(new Position(row, col))) {
                moves.add(new Position(row, col));
                row += d[0];
                col += d[1];
            }
        }
        return moves;
    }

    /**
     * A játékos bástyája a (row, col) mezőre lép. A megtett út minden mezője
     * (a célmezővel együtt) a játékos színét kapja; az ellenfél színét is
     * átszínezi.
     *
     * @param player a játékos
     * @param row    a célmező sora
     * @param col    a célmező oszlopa
     * @throws IllegalArgumentException ha a lépés nem szabályos (lásd legalMoves)
     */
    void move(Player player, int row, int col) {
        Position target = new Position(row, col);
        if (!legalMoves(player).contains(target)) {
            throw new IllegalArgumentException("Illegal move for " + player + ": (" + row + ", " + col + ")");
        }
        Position from = rooks.get(player);
        int dRow = Integer.signum(row - from.row());
        int dCol = Integer.signum(col - from.col());
        int r = from.row();
        int c = from.col();
        while (r != row || c != col) {
            r += dRow;
            c += dCol;
            cells[r][c] = player.cellState();
        }
        rooks.put(player, target);
    }

    /**
     * @param state a keresett állapot
     * @return hány mező van ilyen állapotban
     */
    int count(CellState state) {
        int count = 0;
        for (CellState[] line : cells) {
            for (CellState cell : line) {
                if (cell == state) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * @return true, ha minden mező színt kapott – ekkor ér véget a játék
     */
    boolean isFull() {
        return count(CellState.EMPTY) == 0;
    }

    /**
     * A bástya a kezdőmezőjére kerül, és a mező a gazdája színét kapja.
     */
    private void place(Player player, Position position) {
        rooks.put(player, position);
        cells[position.row()][position.col()] = player.cellState();
    }

    private boolean isInside(int row, int col) {
        return row >= 0 && row < size && col >= 0 && col < size;
    }

    /**
     * Kívülről (a nézetből) érkező hibás index programhiba,
     * ezért kivételt dobunk, nem nyeljük le csendben.
     */
    private void checkInside(int row, int col) {
        if (!isInside(row, col)) {
            throw new IndexOutOfBoundsException("No such cell: (" + row + ", " + col + ")");
        }
    }
}
