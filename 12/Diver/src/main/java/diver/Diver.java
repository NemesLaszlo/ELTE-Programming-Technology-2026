package diver;

import diver.db.JdbcHighScoreRepository;
import diver.model.Game;
import diver.view.DiverGUI;
import javax.swing.SwingUtilities;

/**
 * A program belépési pontja, a rétegek összekötése (composition root): a
 * nézet a backendet kapja, egyetlen objektumként (Game), a backend pedig a
 * JDBC-s tárolót. A Game maga készíti el a ranglista backendjét
 * (Leaderboard) ebből a tárolóból, így a nézet csak a Game-et ismeri: nem
 * tud sem a ranglista kezeléséről, sem a tárolás módjáról. Ha más tárolót
 * akarunk (pl. a tesztekben memóriabelit), csak ez a sor változik; ha más
 * felületet, a backend változatlanul marad.
 */
public class Diver {

    /**
     * @param args a parancssori argumentumok (nem használjuk)
     */
    public static void main(String[] args) {
        // A felületet az eseménykezelő szálon (EDT) építjük fel; a modellt
        // is ott hozzuk létre, mert attól kezdve csak az EDT használja.
        SwingUtilities.invokeLater(() -> new DiverGUI(new Game(new JdbcHighScoreRepository())));
    }

}
