package colorclicker;

import colorclicker.db.JdbcHighScoreRepository;
import colorclicker.model.ColorClickerModel;
import colorclicker.view.ColorClickerGUI;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/**
 * A program belépési pontja, és az egyetlen hely, ahol a rétegeket
 * összekötjük (composition root): a backend (ColorClickerModel) a JDBC-s
 * tárolót kapja, a nézet a backendet. A nézet így egyetlen objektumot kap,
 * és a tárolóról nem tud; ha a tárolót cseréljük (pl. memóriabelire),
 * csak ez a sor változik.
 *
 * A rétegek csomagok (mint a Dodgerben):
 * - colorclicker.model: a backend (ColorClickerModel, a játék és a
 *   ranglista, a határ DTO-i, a tároló interfésze); nincs benne Swing és
 *   java.sql;
 * - colorclicker.view: a Swing-felület; csak a model public API-ját és
 *   DTO-it használja;
 * - colorclicker.db: a JDBC-s tároló (az egyetlen hely, ahol SQL van).
 * Csak ez az osztály ismeri mindhármat. A csomaghatár miatt a FORDÍTÓ
 * kényszeríti ki, hogy a nézet ne nyúljon a backend belső osztályaihoz
 * (Board, Field, Leaderboard csomagszintűek): ami egy csomagban csak
 * megállapodás volt, az így fordítási hiba.
 *
 * @author pinter
 */
public class Colorclicker {

    /**
     * @param args a parancssori argumentumok (nem használjuk)
     */
    public static void main(String[] args) {
        useCrossPlatformLookAndFeel();
        ColorClickerModel model = new ColorClickerModel(new JdbcHighScoreRepository());
        // A felületet az eseménykezelő szálon (EDT) építjük fel.
        SwingUtilities.invokeLater(() -> new ColorClickerGUI(model));
    }

    /**
     * Beállítja a Swing saját, minden rendszeren egyforma kinézetét (Metal).
     *
     * Windowson és Linuxon ez az alapértelmezés, macOS-en viszont a
     * rendszer kinézete (Aqua) az, és az a gombokat maga rajzolja ki: a
     * setBackground színét nem használja, a tábla fehér maradna. Az első
     * komponens létrehozása ELŐTT kell hívni.
     */
    private static void useCrossPlatformLookAndFeel() {
        try {
            UIManager.setLookAndFeel(
                    UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (ReflectiveOperationException
                | UnsupportedLookAndFeelException e) {
            // A Metal a JDK része, ez nem fordulhat elő; ha mégis, marad a
            // rendszer kinézete, a játék attól még játszható.
            System.err.println("A kinézet beállítása nem sikerült: " + e);
        }
    }

}
