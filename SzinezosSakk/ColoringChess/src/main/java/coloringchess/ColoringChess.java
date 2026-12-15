package coloringchess;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import coloringchess.model.GameModel;
import coloringchess.persistence.JdbcScoreRepository;
import coloringchess.view.GameWindow;

/**
 * A program belépési pontja: létrehozza a rétegeket, és összeköti őket.
 *
 * Függőségek iránya: a nézet EGYETLEN backend-objektumot ismer, a
 * GameModel-t – ez a játék, és ez menti a győzelmet és adja a toplistát
 * is. A tárolót, a toplista-osztályt és az adatbázist a nézet nem látja. A
 * backend a tárolást a ScoreRepository interfészen át éri el, ezt a
 * perzisztencia réteg (JdbcScoreRepository) valósítja meg. A modell a
 * nézetet sem ismeri: csak a GameListener felületen keresztül szól.
 *
 * Ez az egyetlen hely, ahol a konkrét tároló kiválasztódik (az iparban ezt
 * "composition root"-nak hívják, nagyobb programban egy DI-keretrendszer,
 * pl. a Spring végzi). Ha MySQL-re vagy más tárolóra váltunk, csak ez a sor
 * változik; ha a felületet cseréljük, a backend egy darabban megy tovább.
 */
public class ColoringChess {

    /** Az adatbázisfájl neve; a program munkakönyvtárában jön létre. */
    private static final String DB_FILE = "coloringchess.db";

    /**
     * @param args a parancssori argumentumok (nem használjuk)
     */
    public static void main(String[] args) {
        GameModel model = new GameModel(new JdbcScoreRepository(DB_FILE));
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
