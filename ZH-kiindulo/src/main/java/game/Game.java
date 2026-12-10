package game;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * A program belépési pontja. Innen indulj ki: jelenleg csak egy üres ablakot
 * nyit meg.
 */
public class Game {

    public static void main(String[] args) {
        // A felületet az eseménykezelő szálon (EDT) építjük fel.
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Game");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(400, 400);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

}
