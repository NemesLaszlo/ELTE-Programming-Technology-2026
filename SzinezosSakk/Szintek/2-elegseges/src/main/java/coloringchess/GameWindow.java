package coloringchess;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.Border;

/**
 * A játék ablaka ÉS a játék szabályai egy osztályban: az elégséges szinthez
 * ennyi elég. A 8 × 8-as táblát gombok rácsa jeleníti meg (kódban létrehozva),
 * egy mezőre kattintva a soron következő játékos bástyája oda lép, ha
 * szabályos a lépés.
 *
 * A mezők állapotát sorszámként tároljuk (EMPTY, WHITE, BLACK), nem
 * színként: így a játék állása független attól, hogyan jelenik meg, és a
 * következő szinten gond nélkül átkerülhet egy külön modell osztályba.
 *
 * Az ablak egy JFrame, amit ez az osztály létrehoz és használ (kompozíció),
 * nem örököl belőle: így a konstruktorban nincs felülírható metódus hívása,
 * és nem kell serialVersionUID sem.
 */
public final class GameWindow {

    /** A tábla oldalhossza. */
    private static final int SIZE = 8;

    /** A mezők és a játékosok sorszáma: színezetlen, világos, sötét. */
    private static final int EMPTY = 0;
    private static final int WHITE = 1;
    private static final int BLACK = 2;
    /** A játékosok neve, a sorszámukkal indexelve. */
    private static final String[] NAMES = {"", "White", "Black"};

    /** A mezők színe a sorszámukkal indexelve (a színezetlen sakktábla-mintás). */
    private static final Color EMPTY_LIGHT = new Color(240, 240, 240);
    private static final Color EMPTY_DARK = new Color(208, 208, 208);
    private static final Color[] COLORS = {null, new Color(250, 212, 110), new Color(80, 120, 176)};
    /** A lehetséges célmezők kerete, és a többi mező ugyanilyen széles, üres kerete. */
    private static final Border HIGHLIGHT = BorderFactory.createLineBorder(new Color(40, 170, 70), 3);
    private static final Border PLAIN = BorderFactory.createEmptyBorder(3, 3, 3, 3);
    /** Egy mező mérete képpontban. */
    private static final int CELL_SIZE = 60;

    private final JFrame frame = new JFrame("Coloring Chess");
    private final JButton[][] buttons = new JButton[SIZE][SIZE];
    private final JLabel statusLabel = new JLabel(" ");

    /** A mezők állapota: cells[sor][oszlop] = EMPTY, WHITE vagy BLACK. */
    private final int[][] cells = new int[SIZE][SIZE];
    /** A bástyák helye, a játékos sorszámával indexelve (a 0. elem nem használt). */
    private final int[] rookRow = new int[3];
    private final int[] rookCol = new int[3];
    /** A soron következő játékos (WHITE vagy BLACK). */
    private int current;

    /**
     * Felépíti az ablakot, és elindítja az első játékot.
     */
    public GameWindow() {
        JPanel board = new JPanel(new GridLayout(SIZE, SIZE, 1, 1));
        board.setBackground(new Color(60, 60, 66));
        board.setBorder(BorderFactory.createLineBorder(new Color(60, 60, 66), 3));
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
     * Új játék: színezetlen tábla, a világos bástya a bal alsó, a sötét a
     * jobb felső sarokban (a kezdőmezőjük a gazdájuk színét kapja), a
     * világos kezd.
     */
    private void newGame() {
        for (int[] line : cells) {
            Arrays.fill(line, EMPTY);
        }
        placeRook(WHITE, SIZE - 1, 0);
        placeRook(BLACK, 0, SIZE - 1);
        current = WHITE;
        refresh();
    }

    private void placeRook(int player, int row, int col) {
        rookRow[player] = row;
        rookCol[player] = col;
        cells[row][col] = player;
    }

    /**
     * A soron következő játékos a (row, col) mezőre kattintott. Ha a lépés
     * szabályos, a bástya odalép, a megtett út a játékos színét kapja, és a
     * másik játékos következik. Ha megtelt a tábla, vége a játéknak.
     */
    private void select(int row, int col) {
        if (!isLegalMove(current, row, col)) {
            return;
        }
        int dRow = Integer.signum(row - rookRow[current]);
        int dCol = Integer.signum(col - rookCol[current]);
        int r = rookRow[current];
        int c = rookCol[current];
        while (r != row || c != col) {
            r += dRow;
            c += dCol;
            cells[r][c] = current;
        }
        rookRow[current] = row;
        rookCol[current] = col;
        current = other(current);
        refresh();
        if (count(EMPTY) == 0) {
            gameOver();
        }
    }

    /**
     * Szabályos-e a lépés: a célmező a bástyával egy sorban VAGY egy
     * oszlopban van (de nem maga a bástya mezője), és az úton (a célmezőt is
     * beleértve) nem áll a másik bástya: rá lépni nem lehet, és a sakkhoz
     * hasonlóan át sem ugorhatja.
     */
    private boolean isLegalMove(int player, int row, int col) {
        int fromRow = rookRow[player];
        int fromCol = rookCol[player];
        // Ferdén nem léphet (egyik sem egyezik), és helyben sem maradhat (mindkettő egyezik).
        if ((row == fromRow) == (col == fromCol)) {
            return false;
        }
        int dRow = Integer.signum(row - fromRow);
        int dCol = Integer.signum(col - fromCol);
        int other = other(player);
        int r = fromRow;
        int c = fromCol;
        while (r != row || c != col) {
            r += dRow;
            c += dCol;
            if (r == rookRow[other] && c == rookCol[other]) {
                return false;
            }
        }
        return true;
    }

    /**
     * A játék vége: a több mezőt színező játékos nyer, egyenlőségnél
     * döntetlen. Az üzenet után új játék kezdődik.
     */
    private void gameOver() {
        int white = count(WHITE);
        int black = count(BLACK);
        String message;
        if (white == black) {
            message = "Draw! Both players colored %d cells.".formatted(white);
        } else {
            message = "Congratulations, %s wins!%nWhite: %d cells, Black: %d cells.".formatted(
                    NAMES[white > black ? WHITE : BLACK], white, black);
        }
        JOptionPane.showMessageDialog(frame, message, "Game over", JOptionPane.INFORMATION_MESSAGE);
        newGame();
    }

    /**
     * @return hány mező van az adott állapotban
     */
    private int count(int state) {
        int count = 0;
        for (int[] line : cells) {
            for (int cell : line) {
                if (cell == state) {
                    count++;
                }
            }
        }
        return count;
    }

    private static int other(int player) {
        return player == WHITE ? BLACK : WHITE;
    }

    /**
     * A gombokat és az állapotsort a játék állásához igazítja: a mező színe,
     * a bástyák betűje (W, B), a lehetséges célmezők kerete.
     */
    private void refresh() {
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                JButton button = buttons[row][col];
                int cell = cells[row][col];
                button.setBackground(cell == EMPTY
                        ? ((row + col) % 2 == 0 ? EMPTY_LIGHT : EMPTY_DARK)
                        : COLORS[cell]);
                if (row == rookRow[WHITE] && col == rookCol[WHITE]) {
                    button.setText("W");
                } else if (row == rookRow[BLACK] && col == rookCol[BLACK]) {
                    button.setText("B");
                } else {
                    button.setText("");
                }
                button.setBorder(isLegalMove(current, row, col) ? HIGHLIGHT : PLAIN);
            }
        }
        statusLabel.setText("Turn: %s   White: %d   Black: %d".formatted(
                NAMES[current], count(WHITE), count(BLACK)));
    }

    /**
     * Létrehoz egy mezőt. A row és col a lambdába "befagyasztott" értékek:
     * mivel a ciklusváltozók nem effectively final-ök, a createButton
     * paramétereként adjuk át őket.
     */
    private JButton createButton(int row, int col) {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(CELL_SIZE, CELL_SIZE));
        button.setFont(button.getFont().deriveFont(Font.BOLD, 24f));
        // A háttérszín csak így látszik minden kinézetnél.
        button.setOpaque(true);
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
