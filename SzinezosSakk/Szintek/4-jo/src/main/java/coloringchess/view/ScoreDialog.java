package coloringchess.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import coloringchess.model.GameModel;
import coloringchess.model.ScoreDto;
import coloringchess.model.StorageException;

/**
 * Az előugró toplista-ablak. Egy táblázatban mutatja a 10 legtöbbet nyert
 * játékost. Az adatokat a backendtől (GameModel.topScores) kéri, DTO-kként:
 * az adatbázisról és a toplista-osztályról nem tud.
 *
 * Modális ablak: amíg nyitva van, a főablakot nem lehet használni. Egy
 * JDialog-ot használ (kompozíció), nem örököl belőle – ld. BoardView.
 */
public final class ScoreDialog {

    private static final String[] COLUMNS = {"#", "Name", "Wins"};

    private final JDialog dialog;
    /**
     * A JTable adatai. A DefaultTableModel a Swing táblázat saját modellje –
     * nem tévesztendő össze a játék modelljével.
     */
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0);

    /**
     * @param owner a főablak (ehhez képest középre kerül)
     * @param model a backend (a játék modellje), amelytől a toplistát kéri
     */
    public ScoreDialog(JFrame owner, GameModel model) {
        this.dialog = new JDialog(owner, "High scores", true);

        JTable table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        // A toplista csak olvasható: egyik cellához sincs szerkesztő.
        table.setDefaultEditor(Object.class, null);
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        table.getColumnModel().getColumn(2).setMaxWidth(60);

        JButton close = new JButton("Close");
        close.addActionListener(e -> dialog.dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(close);

        dialog.add(new JScrollPane(table), BorderLayout.CENTER);
        dialog.add(bottom, BorderLayout.SOUTH);

        load(model);
        dialog.setSize(360, 300);
        dialog.setLocationRelativeTo(owner);
    }

    /**
     * Megjeleníti az ablakot. Modális, ezért a hívás csak a bezárása után tér
     * vissza.
     */
    public void show() {
        dialog.setVisible(true);
    }

    /**
     * Lekéri a backendtől a toplistát, és feltölti vele a táblázatot.
     */
    private void load(GameModel model) {
        try {
            List<ScoreDto> top = model.topScores();
            for (ScoreDto score : top) {
                tableModel.addRow(new Object[]{score.rank(), score.name(), score.wins()});
            }
        } catch (StorageException ex) {
            JOptionPane.showMessageDialog(dialog, ex.getMessage(),
                    "Database error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
