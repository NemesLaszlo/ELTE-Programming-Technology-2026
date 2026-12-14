package diver.view;

import diver.model.Game;
import diver.model.GameStateDto;
import diver.model.HighScoreDto;
import diver.model.SaveScoreRequest;
import diver.model.StorageException;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/**
 * Az ablak: a NÉZET másik fele. A menü, az állapotsor (pálya, gyöngyök,
 * életek, pont, idő), a pálya (GamePanel), és a Timer, ami a játékot
 * hajtja.
 *
 * A játék menete:
 * 1. a Timer TICK_MS-enként meghívja a modell tick-jét (a cápák minden
 *    tizedik ütemben lépnek), lekéri az állapot pillanatképét
 *    (game.getState()), újrarajzolja a pályát és frissíti az állapotsort;
 *    ha közben pályát váltott a játék, az ablak mérete az új pályához
 *    igazodik (pack);
 * 2. ha a pillanatkép szerint vége, a Timer megáll, egy felugró ablak
 *    bekéri a nevet, a modell elmenti a saját eredményét
 *    (game.saveScore(new SaveScoreRequest(name))), megjelenik a ranglista,
 *    és automatikusan új játék indul;
 * 3. a Game ▸ High scores menü bármikor megmutatja a ranglistát (közben a
 *    játék áll), a Game ▸ New game új játékot kezd.
 *
 * A nézet EGYETLEN backend-objektumot ismer és hív: a Game-et (a main adja,
 * a nézet nem hoz létre újat). Mint egy termékben a frontend és a backend:
 * a nézet PARANCSOKAT küld (tick, newGame, a GamePanelből move), egy
 * KÉRÉST (SaveScoreRequest), és csak DTO-kat kap vissza: az állapotot
 * GameStateDto-ként, a ranglistát HighScoreDto-kként. A belső objektumokat
 * (Level, Shark, HighScore) nem is látja. Ezért cserélhető a felület: egy
 * másik nézet ugyanezt a néhány metódust hívná. A ranglista
 * backendjét (Leaderboard) és az adatbázist a Game fedi el: a nézet nem lát
 * SQL-t, kapcsolatot, SQLException-t, és a db csomagot sem importálja. Ha
 * az adatbázis nem érhető el (pl. nem fut a MySQL-konténer), a Game
 * StorageException-t dob, a nézet üzenetet mutat, és a játék attól még
 * játszható.
 */
public class DiverGUI {

    private final JFrame frame;
    private final GamePanel gamePanel;
    private final JLabel levelLabel = new JLabel();
    private final JLabel pearlsLabel = new JLabel();
    private final JLabel livesLabel = new JLabel();
    private final JLabel scoreLabel = new JLabel();
    private final JLabel timeLabel = new JLabel();
    private final Timer timer;
    /** A modell, a backend egésze: a program végéig ugyanaz a példány. */
    private final Game game;
    /** Az utoljára kirajzolt pálya sorszáma: pályaváltáskor pack() kell. */
    private int shownLevel;

    /**
     * @param game a modell (a main köti össze a tárolóval)
     */
    public DiverGUI(Game game) {
        this.game = game;
        shownLevel = game.getState().levelNumber();

        frame = new JFrame("Diver");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setJMenuBar(createMenuBar());

        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 4));
        statusBar.add(levelLabel);
        statusBar.add(pearlsLabel);
        statusBar.add(livesLabel);
        statusBar.add(scoreLabel);
        statusBar.add(timeLabel);
        frame.add(statusBar, BorderLayout.NORTH);

        gamePanel = new GamePanel(game);
        frame.add(gamePanel, BorderLayout.CENTER);

        timer = new Timer(Game.TICK_MS, e -> tick());

        refreshStatus(game.getState());
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        timer.start();
    }

    private JMenuBar createMenuBar() {
        // A menü gyorsbillentyűje: Windowson és Linuxon Ctrl, macOS-en Cmd.
        int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        JMenu gameMenu = new JMenu("Game");
        gameMenu.setMnemonic(KeyEvent.VK_G);

        JMenuItem newGame = new JMenuItem("New game");
        newGame.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, shortcut));
        newGame.addActionListener(e -> newGame());
        gameMenu.add(newGame);

        JMenuItem highScoresItem = new JMenuItem("High scores");
        highScoresItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_H, shortcut));
        highScoresItem.addActionListener(e -> showHighScores());
        gameMenu.add(highScoresItem);

        gameMenu.addSeparator();
        JMenuItem exit = new JMenuItem("Exit");
        exit.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, shortcut));
        exit.addActionListener(e -> System.exit(0));
        gameMenu.add(exit);

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(gameMenu);
        return menuBar;
    }

    /**
     * Egy ütem: a modell lép, a nézet frissül; pályaváltáskor új ablakméret;
     * a játék végén mentés és új játék.
     */
    private void tick() {
        game.tick();
        // Egy pillanatkép az ütem után: ebből dönt és ír az állapotsor.
        GameStateDto state = game.getState();
        if (state.levelNumber() != shownLevel) {
            shownLevel = state.levelNumber();
            gamePanel.updatePreferredSize();
            frame.pack();
        }
        gamePanel.repaint();
        refreshStatus(state);
        if (state.over()) {
            timer.stop();
            gameOver(state);
        }
    }

    /**
     * Az állapotsor a pillanatképből (DTO), nem a modell belső állapotából.
     */
    private void refreshStatus(GameStateDto state) {
        levelLabel.setText("Level: " + state.levelNumber() + "/" + state.levelCount());
        pearlsLabel.setText("Pearls left: " + state.pearlsLeft());
        livesLabel.setText("Lives: " + state.lives());
        scoreLabel.setText("Score: " + state.score());
        long seconds = state.elapsedMillis() / 1000;
        timeLabel.setText(String.format("Time: %d:%02d", seconds / 60, seconds % 60));
    }

    /**
     * A játék vége: név bekérése, mentés, ranglista, új játék. A nézet csak
     * a nevet küldi (SaveScoreRequest); a pontszámot a modell a saját
     * állapotából menti.
     *
     * @param state a befejezett játék pillanatképe (a pontszám a kérdéshez)
     */
    private void gameOver(GameStateDto state) {
        String name = askName(state.score());
        if (name != null) {
            try {
                game.saveScore(new SaveScoreRequest(name));
            } catch (StorageException e) {
                showDatabaseError(e);
            }
        }
        showHighScores();
        newGame();
    }

    /**
     * Addig kérdez, amíg nem üres a név, vagy a játékos a Cancel-t választja.
     *
     * @param score a pontszám, csak a kiíráshoz (a mentéshez a modell a
     * sajátját használja)
     * @return a név, vagy null, ha a játékos nem akarja menteni
     */
    private String askName(int score) {
        String message = "Game over! You collected " + score + " pearls in "
                + timeLabel.getText().substring("Time: ".length()) + ".\nYour name:";
        while (true) {
            String name = JOptionPane.showInputDialog(frame, message, "Game over", JOptionPane.PLAIN_MESSAGE);
            if (name == null) {
                return null;
            }
            if (Game.isValidName(name)) {
                return name.strip();
            }
            message = "Please enter a name (1-" + Game.MAX_NAME_LENGTH + " characters):";
        }
    }

    /**
     * A ranglista: a játék áll, amíg az ablak nyitva van.
     */
    private void showHighScores() {
        boolean wasRunning = timer.isRunning();
        timer.stop();
        try {
            List<HighScoreDto> top = game.topScores();
            new HighScoresDialog(frame, top).setVisible(true);
        } catch (StorageException e) {
            showDatabaseError(e);
        }
        if (wasRunning) {
            timer.start();
        }
    }

    private void showDatabaseError(StorageException e) {
        JOptionPane.showMessageDialog(frame,
                "The database is not available:\n" + e.getMessage()
                + "\n\nCheck the settings in Database.java; with MySQL, is the"
                + " server (the container) running? See the README.",
                "Database error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Új játék ugyanazzal a modellel: a Game visszaállítja magát (newGame),
     * a nézet csak frissül. A GamePanel ugyanazt a Game-et tartja, ezért
     * nem kell neki újat adni; elég a méretét az első pályához igazítani.
     */
    private void newGame() {
        game.newGame();
        GameStateDto state = game.getState();
        shownLevel = state.levelNumber();
        gamePanel.updatePreferredSize();
        gamePanel.repaint();
        frame.pack();
        refreshStatus(state);
        timer.restart();
    }

}
