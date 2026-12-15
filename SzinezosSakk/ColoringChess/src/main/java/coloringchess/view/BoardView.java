package coloringchess.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.border.Border;
import coloringchess.model.CellState;
import coloringchess.model.GameModel;
import coloringchess.model.GameStateDto;
import coloringchess.model.Position;

/**
 * A játéktábla megjelenítése: n × n gomb rácsban (GridLayout), a bástyák a
 * mellékelt képekkel.
 *
 * A gomb megnyomása közvetlenül a modell select() metódusát hívja – a
 * Model-View felépítésben nincs külön vezérlő, a nézet eseménykezelői
 * szólnak a modellnek (parancs befelé). Hogy a lépés szabályos-e, azt a
 * modell dönti el. A gombok színét, a bástyák képét és a lehetséges lépések
 * kiemelését a refresh() állítja be a modelltől kapott pillanatkép
 * (GameStateDto) alapján (DTO kifelé); a táblát (Board) a nézet nem látja, és
 * maga sem tárol játékállapotot.
 *
 * Nem örököl a JPanel-ből, hanem egy JPanel-t használ (kompozíció): így a
 * konstruktorban nincs felülírható metódus hívása, és nem kell
 * serialVersionUID sem – a NetBeans, az IntelliJ és a VS Code sem jelez
 * figyelmeztetést. Az ablak a getComponent()-tel kapja meg a panelt.
 */
public final class BoardView {

    /** A színezetlen mezők, sakktábla-mintában (világos és sötét mező). */
    private static final Color EMPTY_LIGHT = new Color(240, 240, 240);
    private static final Color EMPTY_DARK = new Color(208, 208, 208);
    /** A világos játékos színe. */
    private static final Color WHITE_COLOR = new Color(250, 212, 110);
    /** A sötét játékos színe. */
    private static final Color BLACK_COLOR = new Color(80, 120, 176);
    /** A blokkolt mezők színe. */
    private static final Color BLOCKED_COLOR = new Color(48, 48, 54);
    /** A rácsvonalak (a gombok közötti rés) színe. */
    private static final Color GRID = new Color(60, 60, 66);
    /** A lehetséges célmezők keretének színe. */
    private static final Color HIGHLIGHT = new Color(40, 170, 70);

    /** A tábla mérete képpontban; a mezők mérete ebből jön (pl. 8×8-nál 60). */
    private static final int BOARD_PIXELS = 480;

    /** A bástyák képe eredeti méretben (a resources/images mappából). */
    private final Image whiteRookImage = loadImage("/images/castle-white.png");
    private final Image blackRookImage = loadImage("/images/castle-black.png");

    private final GameModel model;
    private final JPanel panel = new JPanel();
    /** A gombok; buttons[sor][oszlop] a modell (sor, oszlop) mezője. */
    private JButton[][] buttons = new JButton[0][0];
    /** A bástyák képe a mostani mezőmérethez kicsinyítve. */
    private Icon whiteRookIcon;
    private Icon blackRookIcon;
    /** A lehetséges célmezők kerete, és a többi mező ugyanilyen széles, üres kerete. */
    private final Border highlight = BorderFactory.createLineBorder(HIGHLIGHT, 3);
    private final Border plain = BorderFactory.createEmptyBorder(3, 3, 3, 3);

    /**
     * @param model a modell, amelynek az állapotát megjelenítjük, és
     *              amelynek a kattintásokat továbbítjuk
     */
    public BoardView(GameModel model) {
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
     * játéknál kell hívni, ha változhatott a méret. A tábla mérete
     * képpontban mindig ugyanannyi, csak a mezők lesznek nagyobbak vagy
     * kisebbek.
     */
    public void rebuild() {
        int n = model.getState().size();
        int cellSize = BOARD_PIXELS / n;
        int iconSize = cellSize * 4 / 5;
        whiteRookIcon = new ImageIcon(whiteRookImage.getScaledInstance(iconSize, iconSize, Image.SCALE_SMOOTH));
        blackRookIcon = new ImageIcon(blackRookImage.getScaledInstance(iconSize, iconSize, Image.SCALE_SMOOTH));

        panel.removeAll();
        panel.setLayout(new GridLayout(n, n, 1, 1));
        buttons = new JButton[n][n];
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                buttons[row][col] = createButton(row, col, cellSize);
                panel.add(buttons[row][col]);
            }
        }
        refresh();
        // A layout-kezelő újraszámolja a gombok helyét, majd újrarajzolunk.
        panel.revalidate();
        panel.repaint();
    }

    /**
     * A gombokat a modell állapotához igazítja: szín, bástyakép, a
     * lehetséges célmezők kerete. Minden változáskor
     * (GameListener.gameChanged) hívjuk.
     */
    public void refresh() {
        GameStateDto state = model.getState();
        for (int row = 0; row < buttons.length; row++) {
            for (int col = 0; col < buttons[row].length; col++) {
                JButton button = buttons[row][col];
                Position here = new Position(row, col);
                button.setBackground(colorOf(state.cellAt(row, col), row, col));
                if (here.equals(state.whiteRook())) {
                    button.setIcon(whiteRookIcon);
                } else if (here.equals(state.blackRook())) {
                    button.setIcon(blackRookIcon);
                } else {
                    button.setIcon(null);
                }
                button.setBorder(state.isLegalMove(row, col) ? highlight : plain);
            }
        }
    }

    /**
     * A mező állapotához tartozó szín. A színezetlen mezők sakktábla-mintát
     * kapnak: a (sor + oszlop) paritása dönti el, világos vagy sötét.
     */
    private static Color colorOf(CellState state, int row, int col) {
        return switch (state) {
            case EMPTY -> (row + col) % 2 == 0 ? EMPTY_LIGHT : EMPTY_DARK;
            case WHITE -> WHITE_COLOR;
            case BLACK -> BLACK_COLOR;
            case BLOCKED -> BLOCKED_COLOR;
        };
    }

    /**
     * Létrehoz egy mezőt. A row és col a lambdába "befagyasztott" értékek:
     * mivel a ciklusváltozók nem effectively final-ök, a createButton
     * paramétereként adjuk át őket.
     */
    private JButton createButton(int row, int col, int cellSize) {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(cellSize, cellSize));
        // A háttérszín csak így látszik minden kinézetnél.
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.addActionListener(e -> model.select(row, col));
        return button;
    }

    /**
     * Betölt egy képet a program erőforrásai közül (src/main/resources). A
     * Maven a jarba és a target/classes mappába is bemásolja, így minden
     * IDE-ben és java -jar-ral is ugyanígy megtalálható.
     *
     * @param path az erőforrás útvonala, pl. "/images/castle-white.png"
     * @return a kép
     */
    private static Image loadImage(String path) {
        try (InputStream in = BoardView.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing image: " + path);
            }
            return ImageIO.read(in);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not load image: " + path, ex);
        }
    }
}
