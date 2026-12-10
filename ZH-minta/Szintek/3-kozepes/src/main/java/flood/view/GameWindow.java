package flood.view;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import flood.model.BoardSize;
import flood.model.GameListener;
import flood.model.GameModel;

/**
 * A főablak: menü, játéktábla, állapotsor. Ez a NÉZET réteg központja.
 *
 * - Feliratkozik a modellre (implements GameListener), és minden változáskor
 *   frissíti a táblát és az állapotsort.
 * - Győzelemkor gratulál, majd új játékot kezd.
 *
 * Játékállapotot nem tárol: mindent a modelltől kérdez le. A modell nem tud
 * erről az osztályról – csak egy GameListener-t ismer.
 *
 * Az ablak egy JFrame, amit ez az osztály létrehoz és használ (kompozíció),
 * nem örököl belőle – ld. BoardView.
 */
public final class GameWindow implements GameListener {

    private final GameModel model;
    private final JFrame frame = new JFrame("Flood");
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

    /**
     * A modell megváltozott: frissítjük a táblát és az állapotsort.
     */
    @Override
    public void gameChanged() {
        boardView.refresh();
        int cells = model.getSize() * model.getSize();
        statusLabel.setText("Size: %s   Steps: %d   Flooded: %d/%d".formatted(
                model.getBoardSize(), model.getSteps(), model.getFlooded(), cells));
    }

    /**
     * Az egész tábla egyszínű. Az üzenetet invokeLater-rel, a modell
     * select() hívásának befejeződése UTÁN mutatjuk. Így a modell a saját
     * metódusa közben nem kap egy újabb newGame() hívást "belülről".
     */
    @Override
    public void gameWon(int steps) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(frame,
                    "Congratulations, the board is flooded in %d steps!".formatted(steps),
                    "You won", JOptionPane.INFORMATION_MESSAGE);
            startNewGame(model.getBoardSize());
        });
    }

    /**
     * Új játék a megadott mérettel. A gombrácsot újraépítjük, és a pack()
     * az ablak méretét a táblához igazítja.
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
