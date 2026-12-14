package colorclicker.view;

import colorclicker.model.ColorClickerModel;
import colorclicker.model.GameStateDto;
import colorclicker.model.HighScoreDto;
import colorclicker.model.SaveScoreRequest;
import colorclicker.model.StorageException;
import java.awt.BorderLayout;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;

/**
 * Az ablak: a menü, és benne a tábla felülete (BoardGUI). Ez a 8. heti
 * ColorclickerOptimized ablaka, kiegészítve a RANGLISTÁVAL:
 * - a játék végén (gameOver) bekéri a nevet, és a backenddel elmenteti az
 *   eredményt (model.saveScore(new SaveScoreRequest(name))), megmutatja a legjobb időket, és új játékot
 *   indít ugyanakkora táblán;
 * - a Game ▸ High scores menü bármikor megmutatja az aktuális méret
 *   legjobb időit.
 *
 * Az ablak felépítése (komponensfa):
 * <pre>
 * JFrame "Color clicker"
 * ├── JMenuBar: Game menü (New ▸ 5x5, 10x10, 15x15, 20x20; High scores; Exit)
 * └── content pane (BorderLayout)
 *     ├── CENTER: boardGUI.getBoardPanel() – a gombrács (GridLayout)
 *     └── SOUTH:  boardGUI.getTimeLabel()  – az eltelt idő
 * </pre>
 *
 * Új játéknál a backend indítja az új játékot (model.newGame), a régi
 * BoardGUI óráját leállítjuk, a komponenseit kivesszük az ablakból, és egy
 * új BoardGUI-t teszünk a helyükre. Az ablak mérete a pack() hívással
 * igazodik az új táblához.
 *
 * A nézet EGYETLEN backend-objektumot kap és hív: a ColorClickerModel-t
 * (a main adja át). Abban van a játék és a ranglista is. A határon csak
 * DTO-k mennek át, mint egy éles alkalmazás API-ján:
 * - KIFELÉ: a játék állapota GameStateDto (model.getState), a ranglista
 *   HighScoreDto-k (model.topScores);
 * - BEFELÉ: parancsok (newGame(size), click(row, col)) és a mentés kérése
 *   (SaveScoreRequest: csak a név; a méretet és az időt a backend a saját,
 *   befejezett játékából veszi).
 * A nézet a colorclicker.view csomagban van, ezért a backend belső
 * osztályait (Board, Field, Leaderboard: csomagszintűek a
 * colorclicker.model-ben) a FORDÍTÓ nem engedi használni; a tárolóra
 * (colorclicker.db), a HighScore-ra és a java.sql-re pedig nem hivatkozik
 * (ezt egy grep ellenőrzi). Így a felület cserélhető, a backend érintetlen
 * marad. Hogy hány sor látszik a ranglistán, azt sem a nézet dönti el:
 * model.topScores(size) a backend TOP_LIMIT-jét (10) adja.
 * Az adatbázist a backend fedi el: a nézet nem lát SQL-t,
 * kapcsolatot, SQLException-t. Ha az adatbázis nem érhető el (pl. nem fut a
 * MySQL-konténer), a backend StorageException-t dob, a nézet üzenetet
 * mutat, és a játék megy tovább.
 *
 * @author pinter
 */
public class ColorClickerGUI {

    private static final int INITIAL_BOARD_SIZE = 10;
    private static final int[] BOARD_SIZES = {5, 10, 15, 20};

    private final JFrame frame;
    /**
     * A backend: az aktuális játék és a ranglista. Az aktuális tábla
     * méretét is ő tudja (getState().size()); ehhez tartozik a ranglista.
     */
    private final ColorClickerModel model;
    private BoardGUI boardGUI;

    /**
     * Felépíti és megjeleníti az ablakot, és elindítja az első játékot.
     *
     * @param model a backend (a main köti össze a tárolóval)
     */
    public ColorClickerGUI(ColorClickerModel model) {
        this.model = model;
        frame = new JFrame("Color clicker");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setJMenuBar(createMenuBar());

        model.newGame(INITIAL_BOARD_SIZE);
        boardGUI = new BoardGUI(model, this::gameOver);
        frame.getContentPane().add(boardGUI.getBoardPanel(), BorderLayout.CENTER);
        frame.getContentPane().add(boardGUI.getTimeLabel(), BorderLayout.SOUTH);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JMenuBar createMenuBar() {
        JMenu newMenu = new JMenu("New");
        for (int boardSize : BOARD_SIZES) {
            JMenuItem sizeMenuItem = new JMenuItem(boardSize + "x" + boardSize);
            // A lambda a boardSize ciklusváltozót "befagyasztja" (a for-each
            // változója effectively final).
            sizeMenuItem.addActionListener(e -> newGame(boardSize));
            newMenu.add(sizeMenuItem);
        }

        JMenuItem highScoresMenuItem = new JMenuItem("High scores");
        // Windowson és Linuxon Ctrl+H, macOS-en Cmd+H.
        highScoresMenuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_H,
                Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        highScoresMenuItem.addActionListener(e -> showHighScores());

        JMenuItem exitMenuItem = new JMenuItem("Exit");
        exitMenuItem.addActionListener(e -> System.exit(0));

        JMenu gameMenu = new JMenu("Game");
        gameMenu.add(newMenu);
        gameMenu.add(highScoresMenuItem);
        gameMenu.addSeparator();
        gameMenu.add(exitMenuItem);

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(gameMenu);
        return menuBar;
    }

    /**
     * Új játék a megadott méretű táblával: a backend új játékot indít, a
     * régi tábla felülete helyére új kerül.
     */
    private void newGame(int boardSize) {
        boardGUI.stop();
        frame.getContentPane().remove(boardGUI.getBoardPanel());
        frame.getContentPane().remove(boardGUI.getTimeLabel());

        model.newGame(boardSize);
        boardGUI = new BoardGUI(model, this::gameOver);
        frame.getContentPane().add(boardGUI.getBoardPanel(), BorderLayout.CENTER);
        frame.getContentPane().add(boardGUI.getTimeLabel(), BorderLayout.SOUTH);
        // Az ablak mérete igazodik az új táblához.
        frame.pack();
    }

    /**
     * A játék vége (a BoardGUI hívja): név bekérése, mentés, ranglista, új
     * játék ugyanakkora táblán. A mentéshez csak a nevet adjuk át; hogy mi
     * kerül a ranglistára (méret, idő), azt a backend tudja.
     */
    private void gameOver() {
        GameStateDto state = model.getState();
        String name = askName(state.elapsedMillis());
        if (name != null) {
            try {
                // Bejövő DTO: csak a név; a méretet és az időt a backend tudja.
                model.saveScore(new SaveScoreRequest(name));
            } catch (StorageException e) {
                showDatabaseError(e);
            }
        }
        showHighScores();
        newGame(state.size());
    }

    /**
     * Addig kérdez, amíg nem üres a név, vagy a játékos a Cancel-t választja.
     *
     * @return a név, vagy null, ha a játékos nem akarja menteni
     */
    private String askName(long millis) {
        String message = "You have won in " + HighScoresDialog.formatTime(millis) + ".\nYour name:";
        while (true) {
            String name = JOptionPane.showInputDialog(frame, message, "Congrats!", JOptionPane.PLAIN_MESSAGE);
            if (name == null) {
                return null;
            }
            if (ColorClickerModel.isValidName(name)) {
                return name.strip();
            }
            message = "Please enter a name (1-" + ColorClickerModel.MAX_NAME_LENGTH + " characters):";
        }
    }

    /**
     * Az aktuális méret legjobb idői. A játék közben is megnézhető; az óra
     * ilyenkor tovább jár, ez a játékos kockázata.
     */
    private void showHighScores() {
        try {
            int boardSize = model.getState().size();
            List<HighScoreDto> best = model.topScores(boardSize);
            new HighScoresDialog(frame, boardSize, best).setVisible(true);
        } catch (StorageException e) {
            showDatabaseError(e);
        }
    }

    private void showDatabaseError(StorageException e) {
        JOptionPane.showMessageDialog(frame,
                "The database is not available:\n" + e.getMessage()
                + "\n\nCheck the settings in Database.java; with MySQL, is the"
                + " server (the container) running? See the README.",
                "Database error", JOptionPane.ERROR_MESSAGE);
    }

}
