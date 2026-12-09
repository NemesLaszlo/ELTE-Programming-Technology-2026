package dodger;

import dodger.db.JdbcHighScoreRepository;
import dodger.model.Game;
import dodger.view.DodgerGUI;
import javax.swing.SwingUtilities;

/**
 * A program belépési pontja, a "composition root": itt kötjük össze a
 * rétegeket. A modell (Game, benne a ranglistával) a JDBC-s tárolót kapja,
 * a nézet a modellt. A backend így egy egység: a nézet egyetlen objektumot
 * kap, és nem tud a tárolás módjáról; ha más tárolót akarunk, csak ez a sor
 * változik, ha más felületet, a backend marad.
 */
public class Dodger {

    /**
     * @param args a parancssori argumentumok (nem használjuk)
     */
    public static void main(String[] args) {
        // A felületet az eseménykezelő szálon (EDT) építjük fel.
        Game game = new Game(new JdbcHighScoreRepository());
        SwingUtilities.invokeLater(() -> new DodgerGUI(game));
    }

}
