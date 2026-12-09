package dodger.view;

import dodger.model.Direction;
import dodger.model.Game;
import dodger.model.GameStateDto;
import dodger.model.GameStateDto.SpriteDto;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * A játéktér rajzolása és a billentyűzet: a NÉZET egyik fele.
 *
 * A paintComponent a modell állapotát rajzolja ki elemi grafikával: a
 * hajó egy háromszög, az aszteroidák szürke körök, a csillagok sárga
 * csillagok. Az állapotot pillanatképként (GameStateDto, Game.getState)
 * kéri: a modell objektumait (Ship, FallingObject) nem látja, csak
 * változtathatatlan DTO-kat, így rajzolás közben semmit nem ronthat el a
 * backendben. A nézetben nincs állapot: minden a modellből jön, a repaint
 * pedig a Timer minden ütésére megtörténik (DodgerGUI). A modell felé csak
 * parancsokat küld (press / release egy iránnyal).
 *
 * A billentyűzetet KEY BINDING-gel kezeljük (InputMap + ActionMap), nem
 * KeyListener-rel: a key binding akkor is működik, ha nem a panelen van a
 * fókusz, hanem valahol az ablakban (WHEN_IN_FOCUSED_WINDOW). A lenyomás
 * (press) és a felengedés (release) külön esemény: a modell így tudja, hogy
 * a billentyűt lenyomva tartják.
 *
 * A WASD a 3. beadandó előírása; az írás kedvéért a nyilak is ugyanazt
 * csinálják.
 */
@SuppressWarnings("serial") // a JPanel Serializable, de a panelt nem mentjük fájlba
public final class GamePanel extends JPanel {

    private static final Color BACKGROUND = new Color(0x10, 0x10, 0x2A);
    private static final Color SHIP = new Color(0x4F, 0xC3, 0xF7);
    private static final Color ASTEROID = new Color(0x8D, 0x8D, 0x8D);
    private static final Color ASTEROID_EDGE = new Color(0x55, 0x55, 0x55);
    private static final Color STAR = new Color(0xFF, 0xD5, 0x4F);

    /** Billentyű -> irány. A WASD az előírás, a nyilak ráadás. */
    private static final Map<String, Direction> KEYS = Map.of(
            "W", Direction.UP, "UP", Direction.UP,
            "S", Direction.DOWN, "DOWN", Direction.DOWN,
            "A", Direction.LEFT, "LEFT", Direction.LEFT,
            "D", Direction.RIGHT, "RIGHT", Direction.RIGHT);

    /**
     * A modell. Nem cserélődik: új játéknál a modell maga indul újra
     * (Game.newGame), a panel ugyanazt rajzolja tovább.
     */
    private final Game game;

    public GamePanel(Game game) {
        this.game = game;
        setPreferredSize(new Dimension(Game.WIDTH, Game.HEIGHT));
        setBackground(BACKGROUND);
        bindKeys();
    }

    /**
     * Minden billentyűhöz két akció: lenyomás és felengedés. A KeyStroke
     * szövege: "pressed W" / "released W".
     */
    private void bindKeys() {
        for (Map.Entry<String, Direction> entry : KEYS.entrySet()) {
            String key = entry.getKey();
            Direction direction = entry.getValue();
            bind("pressed " + key, "press-" + key, () -> game.press(direction));
            bind("released " + key, "release-" + key, () -> game.release(direction));
        }
    }

    private void bind(String keyStroke, String actionName, Runnable action) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyStroke), actionName);
        getActionMap().put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GameStateDto state = game.getState();
        for (SpriteDto object : state.objects()) {
            if (object.kind() == GameStateDto.Kind.ASTEROID) {
                drawAsteroid(g2, object);
            } else {
                drawStar(g2, object);
            }
        }
        drawShip(g2, state.ship());
    }

    /**
     * A hajó: felfelé mutató háromszög a befoglaló téglalapban.
     */
    private void drawShip(Graphics2D g2, SpriteDto ship) {
        int right = ship.x() + ship.width();
        int bottom = ship.y() + ship.height();
        Polygon triangle = new Polygon();
        triangle.addPoint(ship.x() + ship.width() / 2, ship.y());
        triangle.addPoint(right, bottom);
        triangle.addPoint(ship.x(), bottom);
        g2.setColor(SHIP);
        g2.fillPolygon(triangle);
    }

    /**
     * Az aszteroida: kör, sötétebb szegéllyel.
     */
    private void drawAsteroid(Graphics2D g2, SpriteDto asteroid) {
        g2.setColor(ASTEROID);
        g2.fillOval(asteroid.x(), asteroid.y(), asteroid.width(), asteroid.height());
        g2.setColor(ASTEROID_EDGE);
        g2.drawOval(asteroid.x(), asteroid.y(), asteroid.width() - 1, asteroid.height() - 1);
    }

    /**
     * A csillag: ötágú csillag a befoglaló téglalapba írva. A csúcsok a
     * körön 72 fokonként, a belső pontok köztük, kisebb sugáron.
     */
    private void drawStar(Graphics2D g2, SpriteDto star) {
        double cx = star.x() + star.width() / 2.0;
        double cy = star.y() + star.height() / 2.0;
        double outer = star.width() / 2.0;
        double inner = outer * 0.45;
        Polygon polygon = new Polygon();
        for (int i = 0; i < 10; i++) {
            double radius = (i % 2 == 0) ? outer : inner;
            double angle = Math.toRadians(-90 + i * 36);
            polygon.addPoint((int) Math.round(cx + radius * Math.cos(angle)),
                    (int) Math.round(cy + radius * Math.sin(angle)));
        }
        g2.setColor(STAR);
        g2.fillPolygon(polygon);
    }

}
