package flood;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/**
 * Az alapjáték egyetlen ablakban: a 10×10-es gombrács, a lépésszámláló és a
 * menü, és a játék szabályai is (elárasztás, győzelem).
 *
 * Az Elégséges szinthez ennyi elég. Itt a játék állapota (a színek tömbje,
 * a lépésszám) még a felület osztályában van; a Közepes szinten ez kerül át
 * egy külön, Swing nélküli modell osztályba.
 *
 * Az ablak egy JFrame, amit ez az osztály létrehoz és használ (kompozíció),
 * nem örököl belőle: így a konstruktorban nincs felülírható metódus hívása,
 * és nem kell serialVersionUID sem – egyik IDE sem jelez figyelmeztetést.
 */
public final class GameWindow {

    /** A tábla oldalhossza: 10 × 10 mező. */
    private static final int SIZE = 10;
    /** Egy mező mérete képpontban. */
    private static final int CELL_SIZE = 40;
    /** A négy oldalszomszéd iránya: fel, le, balra, jobbra. */
    private static final int[][] DIRECTIONS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    /** A hat szín; a táblán a szín sorszámát (0..5) tároljuk. */
    private static final Color[] COLORS = {
        new Color(231, 76, 60),     // piros
        new Color(245, 140, 30),    // narancs
        new Color(250, 215, 50),    // sárga
        new Color(46, 184, 92),     // zöld
        new Color(52, 140, 219),    // kék
        new Color(155, 89, 182),    // lila
    };

    private final Random random = new Random();
    private final JFrame frame = new JFrame("Flood");
    private final JButton[][] buttons = new JButton[SIZE][SIZE];
    private final JLabel statusLabel = new JLabel(" ");

    /** A mezők színe: colors[sor][oszlop] a COLORS egy indexe. */
    private final int[][] colors = new int[SIZE][SIZE];
    /** A játékos eddigi lépései. */
    private int steps;

    /**
     * Felépíti az ablakot, és elindítja az első játékot.
     */
    public GameWindow() {
        JPanel board = new JPanel(new GridLayout(SIZE, SIZE, 2, 2));
        board.setBackground(Color.DARK_GRAY);
        board.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 3));
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                buttons[row][col] = createButton(row, col);
                board.add(buttons[row][col]);
            }
        }
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        frame.setJMenuBar(createMenuBar());
        frame.add(board, BorderLayout.CENTER);
        frame.add(statusLabel, BorderLayout.SOUTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        newGame();
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    /**
     * Megjeleníti az ablakot.
     */
    public void show() {
        frame.setVisible(true);
    }

    /**
     * Új játék: véletlen színek, nulla lépés. Ha a tábla véletlenül egyszínű
     * lenne (ez már nyert állás), a jobb alsó mezőt átszínezzük.
     */
    private void newGame() {
        for (int[] line : colors) {
            for (int col = 0; col < SIZE; col++) {
                line[col] = random.nextInt(COLORS.length);
            }
        }
        if (floodedCount() == SIZE * SIZE) {
            colors[SIZE - 1][SIZE - 1] = (colors[SIZE - 1][SIZE - 1] + 1) % COLORS.length;
        }
        steps = 0;
        refresh();
    }

    /**
     * Kattintás a (row, col) mezőre: az elárasztott terület (a bal felső
     * mezőből elérhető, vele egyező színű mezők) a kattintott mező színét
     * kapja. A terület saját színére kattintani nem lépés.
     */
    private void select(int row, int col) {
        int color = colors[row][col];
        if (color == colors[0][0]) {
            return;
        }
        boolean[][] region = region();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (region[r][c]) {
                    colors[r][c] = color;
                }
            }
        }
        steps++;
        refresh();
        if (floodedCount() == SIZE * SIZE) {
            JOptionPane.showMessageDialog(frame,
                    "Congratulations, the board is flooded in %d steps!".formatted(steps),
                    "You won", JOptionPane.INFORMATION_MESSAGE);
            newGame();
        }
    }

    /**
     * Az elárasztott terület: a (0, 0)-ból oldalszomszédokon át elérhető,
     * azonos színű mezők. Szélességi bejárás (BFS) egy sorral.
     */
    private boolean[][] region() {
        boolean[][] region = new boolean[SIZE][SIZE];
        Deque<int[]> queue = new ArrayDeque<>();
        region[0][0] = true;
        queue.add(new int[]{0, 0});
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRECTIONS) {
                int r = cell[0] + d[0];
                int c = cell[1] + d[1];
                if (r >= 0 && r < SIZE && c >= 0 && c < SIZE
                        && !region[r][c] && colors[r][c] == colors[0][0]) {
                    region[r][c] = true;
                    queue.add(new int[]{r, c});
                }
            }
        }
        return region;
    }

    /**
     * @return az elárasztott terület mezőinek száma
     */
    private int floodedCount() {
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
     * A gombok színe és az állapotsor a tábla szerint.
     */
    private void refresh() {
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                buttons[row][col].setBackground(COLORS[colors[row][col]]);
            }
        }
        statusLabel.setText("Steps: %d   Flooded: %d/%d".formatted(
                steps, floodedCount(), SIZE * SIZE));
    }

    /**
     * Létrehoz egy mezőt. A row és col a lambdába "befagyasztott" értékek:
     * mivel a ciklusváltozók nem effectively final-ök, a createButton
     * paramétereként adjuk át őket.
     */
    private JButton createButton(int row, int col) {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(CELL_SIZE, CELL_SIZE));
        // A háttérszín csak így látszik minden kinézetnél.
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.addActionListener(e -> select(row, col));
        return button;
    }

    private JMenuBar createMenuBar() {
        JMenuItem newGameItem = new JMenuItem("New game");
        newGameItem.addActionListener(e -> newGame());

        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));

        JMenu gameMenu = new JMenu("Game");
        gameMenu.add(newGameItem);
        gameMenu.addSeparator();
        gameMenu.add(exitItem);

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(gameMenu);
        return menuBar;
    }
}
