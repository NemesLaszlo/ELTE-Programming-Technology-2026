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
import coloringchess.model.GameStateDto;
import coloringchess.model.Player;
import coloringchess.model.SaveScoreRequest;
import coloringchess.model.StorageException;

/**
 * A főablak: menü, játéktábla, állapotsor. Ez a NÉZET réteg központja.
 *
 * - Feliratkozik a modellre (implements GameListener), és minden változáskor
 *   frissíti a táblát és az állapotsort.
 * - A játék végén győzelemnél bekéri a győztes nevét, és a modellel
 *   elmenteti a győzelmet; döntetlennél csak szól. Utána mindkét esetben
 *   új játék indul.
 *
 * Egyetlen backend-objektumot ismer, a GameModel-t, és vele úgy beszél, mint
 * egy frontend egy szerverrel: befelé parancsokat (select, newGame) és
 * kérés-DTO-t (SaveScoreRequest) küld, kifelé DTO-kat kap (GameStateDto a
 * játék állásáról, ScoreDto a toplistáról). A modell belső objektumait
 * (Board, Score, Leaderboard, tároló) nem látja; az adatbázist sosem hívja
 * közvetlenül: nem lát SQL-t, kapcsolatot, SQLException-t, csak a
 * StorageException-t. A modell nem tud erről az osztályról – csak egy
 * GameListener-t ismer.
 *
 * Az ablak egy JFrame, amit ez az osztály létrehoz és használ (kompozíció),
 * nem örököl belőle – ld. BoardView.
 */
public final class GameWindow implements GameListener {

    /** A backend: a játék, a mentés és a toplista is csak ezen keresztül. */
    private final GameModel model;
    private final JFrame frame = new JFrame("Coloring Chess");
    private final BoardView boardView;
    private final JLabel statusLabel = new JLabel(" ");

    /**
     * Felépíti az ablakot. A megjelenítés a show() hívással történik.
     *
     * @param model a játék modellje, egyben a backend (a tárolót a main adta
     *              át neki, a nézet nem is tud róla)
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
        GameStateDto state = model.getState();
        statusLabel.setText("Turn: %s   White: %d   Black: %d".formatted(
                state.over() ? "-" : state.current(), state.whiteCells(), state.blackCells()));
    }

    /**
     * Minden mező színt kapott, és van győztes. A párbeszédablakokat
     * invokeLater-rel, a modell select() hívásának befejeződése UTÁN nyitjuk meg. Így a modell a saját
     * metódusa közben nem kap egy újabb newGame() hívást "belülről".
     */
    @Override
    public void gameWon(Player winner, int whiteCells, int blackCells) {
        SwingUtilities.invokeLater(() -> handleWin(winner, whiteCells, blackCells));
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
     * Győzelem után: gratulálunk, bekérjük a győztes nevét, és eggyel
     * megnöveltetjük a pontszámát. A névbekérő ablak bezárása után (OK vagy
     * Cancel) ugyanazzal a mérettel automatikusan új játék kezdődik.
     */
    private void handleWin(Player winner, int whiteCells, int blackCells) {
        String message = "Congratulations, %s wins!%nWhite: %d cells, Black: %d cells.".formatted(
                winner, whiteCells, blackCells);
        String name = askName(message, winner);
        // Cancel esetén nem mentünk.
        if (name != null) {
            saveScore(name);
        }
        startNewGame(model.getState().boardSize());
    }

    /**
     * Döntetlen után: üzenet, majd ugyanazzal a mérettel új játék.
     */
    private void endWithMessage(String message, String title) {
        JOptionPane.showMessageDialog(frame, message, title, JOptionPane.INFORMATION_MESSAGE);
        startNewGame(model.getState().boardSize());
    }

    /**
     * Bekéri a győztes nevét. Amíg a név nem érvényes (GameModel.isValidName),
     * újra rákérdez; Cancel esetén null-t ad.
     *
     * @param message a győzelmi üzenet, a kérdés fölött jelenik meg
     * @param winner  a győztes (a kérdésben megnevezzük)
     * @return a levágott (strip), érvényes név, vagy null
     */
    private String askName(String message, Player winner) {
        while (true) {
            String name = JOptionPane.showInputDialog(frame,
                    message + "\n\nEnter the name of the winner (" + winner + "):", "Game over",
                    JOptionPane.QUESTION_MESSAGE);
            if (name == null) {
                return null;
            }
            name = name.strip();
            if (GameModel.isValidName(name)) {
                return name;
            }
            JOptionPane.showMessageDialog(frame,
                    "The name must be 1-" + GameModel.MAX_NAME_LENGTH + " characters long:\n"
                    + "letters, digits, spaces and the . _ ' - characters.",
                    "Invalid name", JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * A győzelmet a backend menti: a nézet csak a nevet küldi
     * (SaveScoreRequest), hogy volt-e győztes, azt a modell a saját
     * állapotából tudja. A nézet így nem is tudna egy döntetlenért vagy
     * félbehagyott játékért pontot adni.
     */
    private void saveScore(String name) {
        try {
            model.saveScore(new SaveScoreRequest(name));
        } catch (StorageException ex) {
            showDatabaseError(ex);
        }
    }

    /**
     * Új játék a megadott mérettel: a gombrácsot újraépítjük.
     */
    private void startNewGame(BoardSize size) {
        model.newGame(size);
        boardView.rebuild();
        frame.pack();
    }

    /**
     * Megnyitja a toplistát (modális ablak).
     */
    private void showScores() {
        new ScoreDialog(frame, model).show();
    }

    private JMenuBar createMenuBar() {
        JMenu newGameMenu = new JMenu("New game");
        for (BoardSize size : BoardSize.values()) {
            JMenuItem item = new JMenuItem(size.toString());
            item.addActionListener(e -> startNewGame(size));
            newGameMenu.add(item);
        }

        JMenuItem scoresItem = new JMenuItem("High scores");
        scoresItem.addActionListener(e -> showScores());

        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));

        JMenu gameMenu = new JMenu("Game");
        gameMenu.add(newGameMenu);
        gameMenu.add(scoresItem);
        gameMenu.addSeparator();
        gameMenu.add(exitItem);

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(gameMenu);
        return menuBar;
    }

    /**
     * A tárolás hibája: üzenet, és a játék megy tovább. A StorageException
     * üzenete már megmondja, mi nem sikerült.
     */
    private void showDatabaseError(StorageException ex) {
        JOptionPane.showMessageDialog(frame, ex.getMessage(),
                "Database error", JOptionPane.ERROR_MESSAGE);
    }
}
