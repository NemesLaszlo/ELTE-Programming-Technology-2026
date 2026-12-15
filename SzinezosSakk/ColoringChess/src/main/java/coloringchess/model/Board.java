package coloringchess.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A játéktábla: n × n mező, és rajta a két bástya.
 *
 * A világos bástya a bal alsó, a sötét a jobb felső sarokból indul (két
 * átellenes sarok, mint a sakkban az a1 és a h8). A kezdőmezőjük már a
 * gazdájuk színét kapja; a többi mező színezetlen, illetve blokkolt.
 *
 * Csak a tábla szabályait tudja (hova léphet egy bástya, mit színez a lépés,
 * hány mező kié), a játékmenetről (ki következik, idő, győzelem) nem tud –
 * az a GameModel dolga. A backend belső osztálya, ezért csomagszintű: a
 * nézet nem is látja.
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
     * Üres tábla a két bástyával a kezdőhelyükön.
     *
     * @param size a tábla oldalhossza
     */
    private Board(int size) {
        this.size = size;
        this.cells = new CellState[size][size];
        for (CellState[] line : cells) {
            Arrays.fill(line, CellState.EMPTY);
        }
        place(Player.WHITE, new Position(size - 1, 0));
        place(Player.BLACK, new Position(0, size - 1));
    }

    /**
     * Új tábla, rajta véletlenszerűen elhelyezett blokkolt mezőkkel. A
     * blokkolt mező nem lehet bástya kezdőmezője.
     *
     * A sorsolást addig ismételjük, amíg a szabad mezők összefüggők
     * (oldalszomszédokon át egymásból elérhetők) nem lesznek. Különben egy
     * blokkolt mezőkkel körbezárt szabad mezőre soha nem léphetne bástya, a
     * tábla soha nem telne meg, és a játék nem érne véget. Kis táblán, kevés
     * blokkolt mezővel ez legfeljebb néhány újrasorsolás.
     *
     * @param size    a tábla oldalhossza
     * @param blocked a blokkolt mezők száma
     * @param random  a véletlenszám-generátor
     * @return az új tábla
     */
    static Board create(int size, int blocked, Random random) {
        while (true) {
            Board board = new Board(size);
            List<Position> free = new ArrayList<>();
            for (int row = 0; row < size; row++) {
                for (int col = 0; col < size; col++) {
                    if (board.cells[row][col] == CellState.EMPTY) {
                        free.add(new Position(row, col));
                    }
                }
            }
            Collections.shuffle(free, random);
            for (Position p : free.subList(0, blocked)) {
                board.cells[p.row()][p.col()] = CellState.BLOCKED;
            }
            if (board.isConnected()) {
                return board;
            }
        }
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
     * függőlegesen, a tábla széléig, egy blokkolt mezőig vagy a másik
     * bástyáig (ezekre lépni és rajtuk áthaladni sem lehet). Egy irányban
     * tehát addig megyünk, amíg szabad mezőt találunk.
     *
     * @param player a játékos
     * @return a mezők, ahová a bástyája léphet (üres, ha sehova)
     */
    List<Position> legalMoves(Player player) {
        Position from = rooks.get(player);
        Position other = rooks.get(player.other());
        List<Position> moves = new ArrayList<>();
        for (int[] d : DIRECTIONS) {
            int row = from.row() + d[0];
            int col = from.col() + d[1];
            while (isInside(row, col) && cells[row][col] != CellState.BLOCKED
                    && !other.equals(new Position(row, col))) {
                moves.add(new Position(row, col));
                row += d[0];
                col += d[1];
            }
        }
        return moves;
    }

    /**
     * @param player a játékos
     * @return true, ha a játékos bástyája léphet valahová
     */
    boolean hasMoves(Player player) {
        return !legalMoves(player).isEmpty();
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
     * @return true, ha minden (nem blokkolt) mező színt kapott – ekkor ér
     *         véget a játék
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

    /**
     * Összefüggők-e a nem blokkolt mezők: szélességi bejárás (BFS) a világos
     * bástya mezőjéből, és megszámoljuk, minden szabad mezőt elértünk-e.
     */
    private boolean isConnected() {
        boolean[][] seen = new boolean[size][size];
        Deque<Position> queue = new ArrayDeque<>();
        Position start = rooks.get(Player.WHITE);
        seen[start.row()][start.col()] = true;
        queue.add(start);
        int reached = 1;
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            for (int[] d : DIRECTIONS) {
                int row = p.row() + d[0];
                int col = p.col() + d[1];
                if (isInside(row, col) && !seen[row][col] && cells[row][col] != CellState.BLOCKED) {
                    seen[row][col] = true;
                    queue.add(new Position(row, col));
                    reached++;
                }
            }
        }
        return reached == size * size - count(CellState.BLOCKED);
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
