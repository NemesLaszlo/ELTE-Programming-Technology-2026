package flood.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import flood.model.BoardSize;
import flood.model.GameListener;
import flood.model.GameModel;
import flood.model.GameStateDto;
import flood.model.SaveScoreRequest;
import flood.model.StorageException;

/**
 * A főablak: menü, játéktábla, állapotsor. Ez a NÉZET réteg központja.
 *
 * - Feliratkozik a modellre (implements GameListener), és minden változáskor
 *   frissíti a táblát és az állapotsort.
 * - Itt van a javax.swing.Timer, amely másodpercenként meghívja a modell
 *   tick() metódusát (időmérés és festékcsepp).
 * - Győzelemkor bekéri a nevet, és a modellel elmenteti az eredményt;
 *   vereségkor csak szól. Utána mindkét esetben új játék indul.
 *
 * Egyetlen backend-objektumot ismer, a GameModel-t, és vele úgy beszél, mint
 * egy frontend egy szerverrel: befelé parancsokat (select, tick, newGame) és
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
    private final JFrame frame = new JFrame("Flood");
    private final BoardView boardView;
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel messageLabel = new JLabel(" ");
    /**
     * Másodpercenként szól. A javax.swing.Timer az eseménykezelő szálon (EDT)
     * futtatja a kódot, így a modellt és a felületet nyugodtan módosíthatja
     * (ellentétben a java.util.Timer-rel, ami külön szálon fut).
     */
    private final Timer timer;

    /**
     * Felépíti az ablakot. A megjelenítés a show() hívással történik.
     *
     * @param model a játék modellje, egyben a backend (a tárolót a main adta
     *              át neki, a nézet nem is tud róla)
     */
    public GameWindow(GameModel model) {
        this.model = model;
        this.boardView = new BoardView(model);
        this.timer = new Timer(1000, e -> model.tick());

        frame.setJMenuBar(createMenuBar());

        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 0, 8));
        messageLabel.setBorder(BorderFactory.createEmptyBorder(0, 8, 4, 8));
        messageLabel.setForeground(new Color(190, 40, 40));
        JPanel statusBar = new JPanel(new GridLayout(2, 1));
        statusBar.add(statusLabel);
        statusBar.add(messageLabel);

        frame.add(boardView.getComponent(), BorderLayout.CENTER);
        frame.add(statusBar, BorderLayout.SOUTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        model.addListener(this);
        gameChanged();
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    /**
     * Megjeleníti az ablakot, és elindítja az órát.
     */
    public void show() {
        frame.setVisible(true);
        timer.start();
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
        int cells = state.size() * state.size();
        statusLabel.setText("Size: %s   Steps: %d/%d   Time: %s   Flooded: %d/%d".formatted(
                state.boardSize(), state.steps(), state.moveLimit(),
                formatTime(state.elapsedSeconds()), state.flooded(), cells));
    }

    /**
     * Festékcsepp hullott: kiírjuk, melyik mezőt festette át a gép
     * (1-től számozva, ahogy az ember számolna).
     */
    @Override
    public void paintDropped(int row, int col) {
        messageLabel.setText("Paint drop: row %d, column %d".formatted(row + 1, col + 1));
    }

    /**
     * Az egész tábla egyszínű. Az időzítőt azonnal leállítjuk; a párbeszéd-
     * ablakokat viszont invokeLater-rel, a modell select()/tick() hívásának
     * befejeződése UTÁN nyitjuk meg. Így a modell a saját metódusa közben
     * nem kap egy újabb newGame() hívást "belülről".
     */
    @Override
    public void gameWon(int steps, int seconds) {
        timer.stop();
        SwingUtilities.invokeLater(() -> handleWin(steps, seconds));
    }

    /**
     * Elfogytak a lépések. Ugyanúgy, mint a győzelemnél: az óra áll, az
     * üzenet a modell hívásának befejeződése után jelenik meg.
     */
    @Override
    public void gameLost(int steps, int seconds) {
        timer.stop();
        SwingUtilities.invokeLater(() -> handleLoss(steps, seconds));
    }

    // ------------------------------------------------------------------
    // Saját műveletek
    // ------------------------------------------------------------------

    /**
     * Győzelem után: gratulálunk, bekérjük a nevet, mentünk, majd ugyanazzal
     * a mérettel automatikusan új játékot kezdünk.
     */
    private void handleWin(int steps, int seconds) {
        String message = "Congratulations, the board is flooded!%n%d steps, %s.".formatted(
                steps, formatTime(seconds));
        String name = askName(message);
        // Cancel esetén nem mentünk.
        if (name != null) {
            saveScore(name);
        }
        startNewGame(model.getState().boardSize());
    }

    /**
     * Vereség után: üzenet, majd ugyanazzal a mérettel új játék.
     */
    private void handleLoss(int steps, int seconds) {
        JOptionPane.showMessageDialog(frame,
                "Out of moves! The board was not flooded in %d steps (%s).".formatted(
                        steps, formatTime(seconds)),
                "Game over", JOptionPane.INFORMATION_MESSAGE);
        startNewGame(model.getState().boardSize());
    }

    /**
     * Bekéri a játékos nevét. Amíg a név nem érvényes (GameModel.isValidName),
     * újra rákérdez; Cancel esetén null-t ad.
     *
     * @param message a győzelmi üzenet, a kérdés fölött jelenik meg
     * @return a levágott (strip), érvényes név, vagy null
     */
    private String askName(String message) {
        while (true) {
            String name = JOptionPane.showInputDialog(frame,
                    message + "\n\nEnter your name for the high scores:", "You won",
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
     * A megnyert játék eredményét a backend menti: a nézet csak a nevet küldi
     * (SaveScoreRequest), a táblaméretet, a lépésszámot és az időt a modell
     * a saját állapotából veszi. A nézet így nem is tudna "kitalált"
     * eredményt menteni.
     */
    private void saveScore(String name) {
        try {
            model.saveScore(new SaveScoreRequest(name));
            showScores();
        } catch (StorageException ex) {
            showDatabaseError(ex);
        }
    }

    /**
     * Új játék a megadott mérettel. A gombrácsot újraépítjük, és a pack()
     * az ablak méretét a táblához igazítja.
     */
    private void startNewGame(BoardSize size) {
        timer.stop();
        model.newGame(size);
        messageLabel.setText(" ");
        boardView.rebuild();
        frame.pack();
        timer.restart();
    }

    /**
     * Megnyitja a toplistát. Amíg nyitva van, az óra áll, hogy a toplista
     * nézegetése ne számítson bele a játékidőbe.
     */
    private void showScores() {
        boolean wasRunning = timer.isRunning();
        timer.stop();
        new ScoreDialog(frame, model, model.getState().boardSize()).show(); // modális: itt vár
        if (wasRunning) {
            timer.start();
        }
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

    /**
     * Másodpercek "pp:mm" alakban, pl. 75 -> "01:15". A toplista is ezt
     * használja.
     *
     * @param seconds a másodpercek száma
     * @return a formázott idő
     */
    static String formatTime(int seconds) {
        return "%02d:%02d".formatted(seconds / 60, seconds % 60);
    }
}
