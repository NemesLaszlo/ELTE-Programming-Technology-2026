package coloringchess;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import coloringchess.model.GameModel;
import coloringchess.view.GameWindow;

/**
 * A program belépési pontja: létrehozza a modellt és a nézetet, és
 * összeköti őket. A nézet a modellt kapja meg; a modell a nézetet nem
 * ismeri, csak a GameListener felületen keresztül szól neki.
 */
public class ColoringChess {

    /**
     * @param args a parancssori argumentumok (nem használjuk)
     */
    public static void main(String[] args) {
        GameModel model = new GameModel();
        // A felületet az eseménykezelő szálon (EDT) építjük fel.
        SwingUtilities.invokeLater(() -> {
            useCrossPlatformLookAndFeel();
            new GameWindow(model).show();
        });
    }

    /**
     * A Swing saját, minden rendszeren egyforma kinézete (Metal).
     *
     * Windowson és Linuxon ez az alapértelmezés, macOS-en viszont a
     * rendszer kinézete (Aqua) az, és az a gombokat maga rajzolja ki: a
     * setBackground színét nem használja, a tábla fehér maradna. Az első
     * komponens létrehozása ELŐTT kell hívni.
     */
    private static void useCrossPlatformLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ex) {
            // A Metal a JDK része, ez nem fordulhat elő; ha mégis, marad az
            // alapértelmezett kinézet, a játék attól még játszható.
            System.err.println("Could not set the look and feel: " + ex.getMessage());
        }
    }
}
