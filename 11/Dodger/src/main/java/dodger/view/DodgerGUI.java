package dodger.view;

import dodger.model.Game;
import dodger.model.GameStateDto;
import dodger.model.HighScoreDto;
import dodger.model.SaveScoreRequest;
import dodger.model.StorageException;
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
 * Az ablak: a NÉZET másik fele. A menü, az állapotsor (pont, élet, idő), a
 * játéktér (GamePanel), és a Timer, ami a játékot hajtja.
 *
 * A játék menete:
 * 1. a Timer TICK_MS-enként meghívja a modell tick-jét, újrarajzolja a
 *    játékteret és frissíti az állapotsort;
 * 2. ha a modell szerint vége, a Timer megáll, egy felugró ablak bekéri a
 *    nevet, a modell elmenti az eredményt (saveScore), megjelenik a
 *    ranglista, és automatikusan új játék indul (newGame);
 * 3. a Game ▸ High scores menü bármikor megmutatja a ranglistát (közben a
 *    játék áll), a Game ▸ New game új játékot kezd.
 *
 * A nézet csak a BACKENDET hívja, és abból is egyetlen objektumot: a
 * Game-et. A játékhoz és a ranglistához is ezt kapja (a main adja át).
 * A határ olyan, mint egy éles alkalmazásban: a nézet PARANCSOKAT küld
 * (tick, newGame, press/release, saveScore egy SaveScoreRequest-tel, amiben
 * csak a név van: a pontszámot a modell tudja), és csak DTO-kat kap vissza:
 * a játék állapotát pillanatképként (GameStateDto), a ranglistát
 * HighScoreDto-kként. A modell objektumait nem látja, ezért a felület
 * lecserélhető anélkül, hogy a backendhez nyúlnánk. Az adatbázist a
 * backend fedi el: a nézet nem lát SQL-t, kapcsolatot, SQLException-t, és
 * a ranglista belső osztályait sem. Ha az adatbázis nem érhető el (pl. nem fut a
 * MySQL-konténer), a Game StorageException-t dob, a nézet üzenetet mutat,
 * és a játék attól még játszható.
 */
public class DodgerGUI {

    private final JFrame frame;
    private final GamePanel gamePanel;
    private final JLabel scoreLabel = new JLabel();
    private final JLabel livesLabel = new JLabel();
    private final JLabel timeLabel = new JLabel();
    private final Timer timer;
    /**
     * A modell (a backend): a program egész futása alatt ugyanaz; új játék
     * a game.newGame() hívással indul.
     */
    private final Game game;

    /**
     * @param game a modell, a ranglistával együtt (a main hozza létre a
     * tárolóval); a nézet nem tudja, hova ment
     */
    public DodgerGUI(Game game) {
        this.game = game;

        frame = new JFrame("Dodger");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setJMenuBar(createMenuBar());

        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 4));
        statusBar.add(scoreLabel);
        statusBar.add(livesLabel);
        statusBar.add(timeLabel);
        frame.add(statusBar, BorderLayout.NORTH);

        gamePanel = new GamePanel(game);
        frame.add(gamePanel, BorderLayout.CENTER);

        timer = new Timer(Game.TICK_MS, e -> tick());

        refreshStatus();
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
     * Egy ütem: a modell lép, a nézet frissül; a játék végén mentés és új
     * játék.
     */
    private void tick() {
        game.tick();
        gamePanel.repaint();
        refreshStatus();
        if (game.getState().over()) {
            timer.stop();
            gameOver();
        }
    }

    private void refreshStatus() {
        GameStateDto state = game.getState();
        scoreLabel.setText("Score: " + state.score());
        livesLabel.setText("Lives: " + state.lives());
        long seconds = state.elapsedMillis() / 1000;
        timeLabel.setText(String.format("Time: %d:%02d", seconds / 60, seconds % 60));
    }

    /**
     * A játék vége: név bekérése, mentés, ranglista, új játék.
     */
    private void gameOver() {
        String name = askName();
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
     * @return a név, vagy null, ha a játékos nem akarja menteni
     */
    private String askName() {
        String message = "Game over! Your score: " + game.getState().score()
                + " in " + timeLabel.getText().substring("Time: ".length()) + ".\nYour name:";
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
     * Új játék ugyanabban a modellben: a nézet nem hoz létre új Game-et,
     * csak újraindítja; a panel így ugyanazt a modellt rajzolja tovább.
     */
    private void newGame() {
        game.newGame();
        gamePanel.repaint();
        refreshStatus();
        timer.restart();
    }

}
