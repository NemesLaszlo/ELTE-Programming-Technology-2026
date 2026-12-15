package coloringchess.view;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import coloringchess.model.BoardSize;
import coloringchess.model.GameListener;
import coloringchess.model.GameModel;
import coloringchess.model.Player;

/**
 * A főablak: menü, játéktábla, állapotsor. Ez a NÉZET réteg központja.
 *
 * - Feliratkozik a modellre (implements GameListener), és minden változáskor
 *   frissíti a táblát és az állapotsort.
 * - A játék végén gratulál a győztesnek, vagy döntetlent hirdet, majd új
 *   játékot kezd.
 *
 * A modellt parancsokkal (select, newGame) lépteti, és a lekérdező
 * metódusaival kérdezi; játékállapotot maga nem tárol. A modell nem tud
 * erről az osztályról – csak egy GameListener-t ismer.
 *
 * Az ablak egy JFrame, amit ez az osztály létrehoz és használ (kompozíció),
 * nem örököl belőle – ld. BoardView.
 */
public final class GameWindow implements GameListener {

    /** A játék modellje. */
    private final GameModel model;
    private final JFrame frame = new JFrame("Coloring Chess");
    private final BoardView boardView;
    private final JLabel statusLabel = new JLabel(" ");

    /**
     * Felépíti az ablakot. A megjelenítés a show() hívással történik.
     *
     * @param model a játék modellje
     */
    public GameWindow(GameModel model) {
        this.model = model;
        this.boardView = new BoardView(model);

        frame.setJMenuBar(createMenuBar());

        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        frame.add(boardView.getComponent(), BorderLayout.CENTER);
        frame.add(statusLabel, BorderLayout.SOUTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        model.addListener(this);
        gameChanged();
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    /**
     * Megjeleníti az ablakot.
     */
    public void show() {
        frame.setVisible(true);
    }

    // ------------------------------------------------------------------
    // GameListener – a modell értesítései
    // ------------------------------------------------------------------

    /**
     * A modell megváltozott: frissítjük a táblát és az állapotsort.
     */
    @Override
    public void gameChanged() {
        boardView.refresh();
        statusLabel.setText("Turn: %s   White: %d   Black: %d".formatted(
                model.isOver() ? "-" : model.getCurrent(),
                model.cellsOf(Player.WHITE), model.cellsOf(Player.BLACK)));
    }

    /**
     * Minden mező színt kapott, és van győztes. Az üzenetet invokeLater-rel,
     * a modell select() hívásának befejeződése UTÁN jelenítjük meg. Így a
     * modell a saját metódusa közben nem kap egy újabb newGame() hívást
     * "belülről".
     */
    @Override
    public void gameWon(Player winner, int whiteCells, int blackCells) {
        SwingUtilities.invokeLater(() -> endWithMessage(
                "Congratulations, %s wins!%nWhite: %d cells, Black: %d cells.".formatted(
                        winner, whiteCells, blackCells), "Game over"));
    }

    /**
     * Minden mező színt kapott, döntetlen. Ugyanúgy, mint a győzelemnél: az
     * üzenet a modell hívásának befejeződése után jelenik meg.
     */
    @Override
    public void gameDrawn(int whiteCells, int blackCells) {
        SwingUtilities.invokeLater(() -> endWithMessage(
                "Draw! Both players colored %d cells.".formatted(whiteCells), "Draw"));
    }

    // ------------------------------------------------------------------
    // Saját műveletek
    // ------------------------------------------------------------------

    /**
     * A játék vége: üzenet, majd ugyanazzal a mérettel új játék.
     */
    private void endWithMessage(String message, String title) {
        JOptionPane.showMessageDialog(frame, message, title, JOptionPane.INFORMATION_MESSAGE);
        startNewGame(model.getBoardSize());
    }

    /**
     * Új játék a megadott mérettel: a gombrácsot újraépítjük.
     */
    private void startNewGame(BoardSize size) {
        model.newGame(size);
        boardView.rebuild();
        frame.pack();
    }

    private JMenuBar createMenuBar() {
        JMenu newGameMenu = new JMenu("New game");
        for (BoardSize size : BoardSize.values()) {
            JMenuItem item = new JMenuItem(size.toString());
            item.addActionListener(e -> startNewGame(size));
            newGameMenu.add(item);
        }

        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));

        JMenu gameMenu = new JMenu("Game");
        gameMenu.add(newGameMenu);
        gameMenu.addSeparator();
        gameMenu.add(exitItem);

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(gameMenu);
        return menuBar;
    }
}
