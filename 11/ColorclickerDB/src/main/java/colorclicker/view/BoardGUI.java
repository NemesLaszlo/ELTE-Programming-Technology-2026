package colorclicker.view;

import colorclicker.model.ColorClickerModel;
import colorclicker.model.FieldDto;
import colorclicker.model.GameStateDto;
import colorclicker.model.Position;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * A tábla felülete (az MV "V" betűje: a nézet). OPTIMALIZÁLT változat.
 *
 * A nézet felépíti a gombrácsot és az órát, az eseménykezelője meghívja a
 * backendet (a ColorClickerModel.click parancsot, ami a Board-nak
 * továbbítja), majd a visszakapott lista alapján CSAK A VÁLTOZOTT gombokat
 * frissíti, a backend pillanatképéből (GameStateDto, getState). A nézetben nincs állapot és nincs szabály:
 * nem tudja, hány mező színeződik ki, és milyen színnel, ezt mind a modell
 * dönti el.
 *
 * Mi történik egy kattintásra? (click)
 * 1. ha a mezőre nem lehet kattintani (már színes), nem történik semmi;
 * 2. a modell kiszínezi a mezőt és a véletlen mezőket, és visszaadja a
 *    helyüket (5 mező);
 * 3. a nézet egy pillanatképet kér (getState), és abból ezt az 5 gombot
 *    frissíti: a 20 × 20-as táblán 5-öt a 400 helyett;
 * 4. frissül az óra, és ha a modell szerint vége a játéknak, az óra megáll,
 *    és a BoardGUI szól az ablaknak (onGameOver): az kéri be a nevet, menti
 *    az eredményt az adatbázisba, és indít új játékot.
 *
 * Ez a 8. heti ColorclickerOptimized BoardGUI-ja, három változással:
 * - a táblát NEM a BoardGUI hozza létre (new Board), hanem a backend
 *   (ColorClickerModel.newGame); a BoardGUI a kész játékot kapja a
 *   modellben, és a modell aktuális táblájának méretével épít gombrácsot;
 * - a nézet nem a Board mezőit (Field) olvassa, hanem a módosíthatatlan
 *   pillanatképet (GameStateDto, benne FieldDto-k): CSAK DTO-BÓL RAJZOL,
 *   így a backend állapotát nem tudja megváltoztatni, és a Board belseje
 *   átírható anélkül, hogy a nézethez nyúlni kellene;
 * - a játék vége: üzenet helyett az onGameOver visszahívás.
 * A BoardGUI csak a ColorClickerModel-t és a DTO-kat ismeri: a Board-ot és
 * a Field-et nem is látja (csomagszintűek a colorclicker.model-ben, a
 * fordító tiltja), sem a ranglistáról, sem az adatbázisról nem tud.
 *
 * @author pinter
 */
public class BoardGUI {

    /** Egy gomb mérete képpontban. */
    private static final Dimension BUTTON_SIZE = new Dimension(80, 40);
    /** Az óra ennyi ezredmásodpercenként frissül. */
    private static final int TIMER_DELAY = 10;

    /**
     * A backend: az aktuális játék (tábla, kattintások, idő, szabályok) és a
     * ranglista. A BoardGUI ebből csak a játékot használja.
     */
    private final ColorClickerModel model;
    /** A gombok; buttons[sor][oszlop] a modell (sor, oszlop) mezője. */
    private final JButton[][] buttons;
    private final JPanel boardPanel;
    private final JLabel timeLabel;
    /**
     * Az óra. A Timer a Swing része, az eseménykezelője az EDT-n fut, ezért
     * nyúlhat a komponensekhez. A nézeté, mert a megjelenítés frissítése a
     * dolga; az időt a modell méri.
     */
    private final Timer timer;
    /** Ezt hívjuk, amikor a játéknak vége (az ablak adja). */
    private final Runnable onGameOver;

    /**
     * Felépíti a gombrácsot és az órát a modell AKTUÁLIS játékához, és
     * elindítja az óra kijelzését. A játékot előtte a hívónak kell
     * elindítania (model.newGame).
     *
     * @param model a backend, benne a már elindított játékkal
     * @param onGameOver ezt hívja meg, amikor a tábla kiszíneződött
     */
    public BoardGUI(ColorClickerModel model, Runnable onGameOver) {
        this.model = model;
        this.onGameOver = onGameOver;
        int boardSize = model.getState().size();
        boardPanel = new JPanel(new GridLayout(boardSize, boardSize));
        buttons = new JButton[boardSize][boardSize];
        for (int row = 0; row < boardSize; row++) {
            for (int col = 0; col < boardSize; col++) {
                JButton button = new JButton();
                button.setPreferredSize(BUTTON_SIZE);
                // Minden gomb saját eseménykezelőt kap, ami tudja a gomb
                // helyét (ld. ButtonListener).
                button.addActionListener(new ButtonListener(row, col));
                buttons[row][col] = button;
                boardPanel.add(button);
            }
        }

        timeLabel = new JLabel(" ");
        timeLabel.setHorizontalAlignment(JLabel.RIGHT);
        timer = new Timer(TIMER_DELAY, e -> refreshTime());

        refreshAll();
        timer.start();
    }

    /**
     * Kattintás egy mezőre: a modell módosítása, majd a változott gombok
     * frissítése.
     */
    private void click(int row, int col) {
        // A már színes mezőre kattintás hatástalan. Ezt a modell dönti el,
        // a nézet csak megkérdezi.
        if (!model.canClick(row, col)) {
            return;
        }
        List<Position> changed = model.click(row, col);
        // A kattintás utáni állapot egyetlen pillanatképben.
        GameStateDto state = model.getState();
        // Az optimalizálás: csak a változott gombokat frissítjük.
        for (Position position : changed) {
            refreshField(state, position);
        }
        refreshTime();
        if (state.over()) {
            timer.stop();
            onGameOver.run();
        }
    }

    /**
     * Egy gomb beállítása a pillanatkép megfelelő mezője alapján. Ez az
     * egyetlen hely, ahol a nézet egy mező állapotát olvassa.
     */
    private void refreshField(GameStateDto state, Position position) {
        FieldDto field = state.field(position);
        JButton button = buttons[position.row()][position.col()];
        if (field.isEmpty()) {
            button.setBackground(null);
            button.setText("");
        } else {
            // A modell egész számként tárolja a színt, a Color itt készül.
            button.setBackground(new Color(field.rgb()));
            button.setText(String.valueOf(field.number()));
        }
    }

    /**
     * Az óra frissítése. Másodpercenként százszor fut, ezért nem kér teljes
     * pillanatképet, csak az időt (model.getElapsedMillis, egy szám): mint
     * egy könnyű státusz-lekérdezés a teljes állapot helyett.
     */
    private void refreshTime() {
        timeLabel.setText(model.getElapsedMillis() + " ms");
    }

    /**
     * A teljes felület frissítése egy pillanatképből. Csak induláskor kell:
     * utána minden kattintás pontosan a változott gombokat frissíti.
     */
    private void refreshAll() {
        GameStateDto state = model.getState();
        for (int row = 0; row < state.size(); row++) {
            for (int col = 0; col < state.size(); col++) {
                refreshField(state, new Position(row, col));
            }
        }
        refreshTime();
    }

    /**
     * Megállítja az órát. Akkor kell hívni, ha a táblát eldobjuk (új játék),
     * különben a Timer tovább járna, és a régi tábla a memóriában maradna.
     */
    public void stop() {
        timer.stop();
    }

    public JPanel getBoardPanel() {
        return boardPanel;
    }

    public JLabel getTimeLabel() {
        return timeLabel;
    }

    /**
     * Egy gomb eseménykezelője. Névvel rendelkező belső osztály, mert
     * paramétere van (a gomb helye), és minden gomb kap egyet. Csak
     * továbbít: a szabályok a modellben vannak.
     */
    class ButtonListener implements ActionListener {

        private final int row;
        private final int col;

        public ButtonListener(int row, int col) {
            this.row = row;
            this.col = col;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            click(row, col);
        }

    }

}
