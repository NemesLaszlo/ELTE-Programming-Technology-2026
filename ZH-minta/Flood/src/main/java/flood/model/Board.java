package flood.model;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/**
 * A játéktábla: n × n mező, mindegyiknek van egy színe (0 .. COLOR_COUNT-1).
 *
 * A színeket egész számként tároljuk, nem java.awt.Color-ként: a modell nem
 * használ Swing / AWT osztályt. Hogy a 0-s szín piros vagy kék, az a nézet
 * dolga (BoardView.COLORS).
 *
 * Az ELÁRASZTOTT TERÜLET (régió) a bal felső mezőből, a (0, 0)-ból
 * oldalszomszédokon át elérhető, vele azonos színű mezők halmaza. Ezt nem
 * tároljuk, hanem mindig kiszámoljuk (region): így nem kell külön
 * karbantartani, és nem is romolhat el.
 *
 * Csak a tábla szabályait tudja (elárasztás, egyszínű-e a tábla), a
 * játékmenetről (lépésszám, idő, győzelem) nem tud – az a GameModel dolga.
 * A backend belső osztálya, ezért csomagszintű: a nézet nem is látja.
 *
 * Sor- és oszlopindexek 0-tól n-1-ig mennek; a (0, 0) a bal felső sarok.
 */
class Board {

    /** Ennyi különböző szín van a játékban. */
    static final int COLOR_COUNT = 6;

    /** A négy oldalszomszéd iránya: fel, le, balra, jobbra. */
    private static final int[][] DIRECTIONS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    /** A tábla oldalhossza. */
    private final int size;
    /** A mezők színe: colors[sor][oszlop]. */
    private final int[][] colors;

    /**
     * Csak a random() hívja, a már kitöltött színtömbbel.
     */
    private Board(int[][] colors) {
        this.size = colors.length;
        this.colors = colors;
    }

    /**
     * Véletlen színekkel kitöltött tábla, amely biztosan NEM egyszínű (az
     * már kész, nyert állás lenne). Ha a sorsolás mégis egyszínű táblát adna
     * (kis táblán elvileg előfordulhat), a jobb alsó mezőt átszínezzük.
     *
     * @param size   a tábla oldalhossza
     * @param random a véletlenszám-generátor
     * @return az új tábla
     */
    static Board random(int size, Random random) {
        int[][] colors = new int[size][size];
        for (int[] line : colors) {
            for (int col = 0; col < size; col++) {
                line[col] = random.nextInt(COLOR_COUNT);
            }
        }
        Board board = new Board(colors);
        if (board.isUniform()) {
            int last = size - 1;
            board.paint(last, last, (board.colorAt(last, last) + 1) % COLOR_COUNT);
        }
        return board;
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
     * @return a mező színe
     */
    int colorAt(int row, int col) {
        checkInside(row, col);
        return colors[row][col];
    }

    /**
     * Az elárasztott terület: a (0, 0)-ból oldalszomszédokon át elérhető,
     * azonos színű mezők. Szélességi bejárás (BFS) egy sorral (Deque).
     *
     * @return region[sor][oszlop] igaz, ha a mező az elárasztott területhez tartozik
     */
    boolean[][] region() {
        boolean[][] region = new boolean[size][size];
        int color = colors[0][0];
        Deque<int[]> queue = new ArrayDeque<>();
        region[0][0] = true;
        queue.add(new int[]{0, 0});
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRECTIONS) {
                int row = cell[0] + d[0];
                int col = cell[1] + d[1];
                if (isInside(row, col) && !region[row][col] && colors[row][col] == color) {
                    region[row][col] = true;
                    queue.add(new int[]{row, col});
                }
            }
        }
        return region;
    }

    /**
     * @return az elárasztott terület mezőinek száma
     */
    int regionSize() {
        int count = 0;
        for (boolean[] line : region()) {
            for (boolean inside : line) {
                if (inside) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Elárasztás: az elárasztott terület minden mezője a megadott színt
     * kapja. Ezzel a terület magától "elnyeli" a vele szomszédos, ilyen
     * színű mezőket (a következő region() hívás már velük együtt számol).
     *
     * @param color az új szín
     * @return false, ha a terület már ilyen színű volt (ekkor nem történt semmi)
     */
    boolean flood(int color) {
        checkColor(color);
        if (color == colors[0][0]) {
            return false;
        }
        boolean[][] region = region();
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                if (region[row][col]) {
                    colors[row][col] = color;
                }
            }
        }
        return true;
    }

    /**
     * Egyetlen mezőt fest át (a festékcsepp szabályhoz és a véletlen tábla
     * javításához, ld. random).
     *
     * @param row   a sor indexe
     * @param col   az oszlop indexe
     * @param color az új szín
     */
    void paint(int row, int col, int color) {
        checkInside(row, col);
        checkColor(color);
        colors[row][col] = color;
    }

    /**
     * @return true, ha minden mező egyforma színű – ez a győzelem feltétele
     */
    boolean isUniform() {
        return regionSize() == size * size;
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

    private static void checkColor(int color) {
        if (color < 0 || color >= COLOR_COUNT) {
            throw new IllegalArgumentException("No such color: " + color);
        }
    }
}
