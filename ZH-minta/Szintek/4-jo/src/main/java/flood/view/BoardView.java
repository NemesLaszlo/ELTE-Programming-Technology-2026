package flood.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import flood.model.GameModel;
import flood.model.GameStateDto;

/**
 * A játéktábla megjelenítése: n × n gomb rácsban (GridLayout).
 *
 * A gomb megnyomása közvetlenül a modell select() metódusát hívja – a
 * Model-View felépítésben nincs külön vezérlő, a nézet eseménykezelői
 * szólnak a modellnek (parancs befelé). A gombok színét a refresh() állítja
 * be a modelltől kapott pillanatkép (GameStateDto) alapján (DTO kifelé); a
 * táblát (Board) a nézet nem látja, és maga sem tárol játékállapotot.
 *
 * Nem örököl a JPanel-ből, hanem egy JPanel-t használ (kompozíció): így a
 * konstruktorban nincs felülírható metódus hívása, és nem kell
 * serialVersionUID sem – a NetBeans, az IntelliJ és a VS Code sem jelez
 * figyelmeztetést. Az ablak a getComponent()-tel kapja meg a panelt.
 */
public final class BoardView {

    /**
     * A modell színeihez (0..COLOR_COUNT-1) tartozó megjelenítési színek. A
     * modell csak a szín sorszámát tudja; hogy az milyen színű, az a nézet
     * dolga.
     */
    static final Color[] COLORS = {
        new Color(231, 76, 60),     // piros
        new Color(245, 140, 30),    // narancs
        new Color(250, 215, 50),    // sárga
        new Color(46, 184, 92),     // zöld
        new Color(52, 140, 219),    // kék
        new Color(155, 89, 182),    // lila
    };

    /** A rácsvonalak (a gombok közötti rés) színe. */
    private static final Color GRID = new Color(40, 40, 46);
    /** Egy mező mérete képpontban. */
    private static final int CELL_SIZE = 40;

    private final GameModel model;
    private final JPanel panel = new JPanel();
    /** A gombok; buttons[sor][oszlop] a modell (sor, oszlop) mezője. */
    private JButton[][] buttons = new JButton[0][0];

    /**
     * @param model a modell, amelynek az állapotát megjelenítjük, és
     *              amelynek a kattintásokat továbbítjuk
     */
    public BoardView(GameModel model) {
        if (COLORS.length != GameModel.COLOR_COUNT) {
            throw new IllegalStateException("The view needs one color for each model color");
        }
        this.model = model;
        panel.setBackground(GRID);
        panel.setBorder(BorderFactory.createLineBorder(GRID, 3));
        rebuild();
    }

    /**
     * @return a tábla Swing-komponense, amit az ablak elhelyez
     */
    public JComponent getComponent() {
        return panel;
    }

    /**
     * Újraépíti a gombrácsot a modell aktuális táblamérete szerint. Új
     * játéknál kell hívni, ha változhatott a méret. Utána az ablakon pack()
     * kell, hogy az ablak mérete igazodjon a táblához.
     */
    public void rebuild() {
        int n = model.getState().size();
        panel.removeAll();
        panel.setLayout(new GridLayout(n, n, 2, 2));
        buttons = new JButton[n][n];
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                buttons[row][col] = createButton(row, col);
                panel.add(buttons[row][col]);
            }
        }
        refresh();
        // A layout-kezelő újraszámolja a gombok helyét, majd újrarajzolunk.
        panel.revalidate();
        panel.repaint();
    }

    /**
     * A gombok színét a modell állapotához igazítja. Minden változáskor
     * (GameListener.gameChanged) hívjuk.
     */
    public void refresh() {
        GameStateDto state = model.getState();
        for (int row = 0; row < buttons.length; row++) {
            for (int col = 0; col < buttons[row].length; col++) {
                buttons[row][col].setBackground(COLORS[state.colorAt(row, col)]);
            }
        }
    }

    /**
     * Létrehoz egy mezőt. A row és col a lambdába "befagyasztott" értékek:
     * mivel a ciklusváltozók nem effectively final-ök, a createButton
     * paramétereként adjuk át őket.
     */
    private JButton createButton(int row, int col) {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(CELL_SIZE, CELL_SIZE));
        // A háttérszín csak így látszik minden kinézetnél.
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.addActionListener(e -> model.select(row, col));
        return button;
    }
}
