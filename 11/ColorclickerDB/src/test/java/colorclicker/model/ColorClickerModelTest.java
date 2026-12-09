package colorclicker.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.Test;

/**
 * A backend egészének (ColorClickerModel: játék + ranglista együtt) tesztjei,
 * ablak és adatbázis nélkül: a tároló memóriabeli
 * (InMemoryHighScoreRepository), a Random rögzített magú, az óra pedig egy
 * mező, amit a teszt léptet. Így pontosan tudjuk, mennyi ideig tartott a
 * játék, és ellenőrizhető, hogy a backend a SAJÁT eredményét menti: a
 * nézet csak a nevet adja (SaveScoreRequest).
 *
 * A teszt ugyanazon a felületen (API) éri el a backendet, mint a nézet:
 * parancsok be (newGame, click, saveScore), DTO-k ki (getState, topScores).
 * Külön tesztek ellenőrzik, hogy a pillanatkép (GameStateDto) valóban
 * pillanatkép: a backend későbbi lépései nem írják át, és rajta keresztül a
 * backend nem módosítható.
 */
public class ColorClickerModelTest {

    private static final int SEED = 42;

    private final InMemoryHighScoreRepository repository = new InMemoryHighScoreRepository();
    /** Az óra állása ezredmásodpercben; a teszt állítja. */
    private long now = 1_000;
    private final ColorClickerModel model = new ColorClickerModel(repository, new Random(SEED), () -> now);

    /**
     * Végigjátssza az aktuális játékot: sorban minden kattintható mezőre
     * kattint, amíg vége nincs.
     */
    private void playToTheEnd() {
        int size = model.getState().size();
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                if (model.canClick(row, col)) {
                    model.click(row, col);
                }
            }
        }
        assertTrue(model.getState().over());
    }

    /** Új játék 1000-kor, vége 4500-kor: az idő 3500 ms. */
    private void finishedGame(int size) {
        now = 1_000;
        model.newGame(size);
        now = 4_500;
        playToTheEnd();
    }

    @Test
    public void newGameStartsAnEmptyBoardOfTheGivenSize() {
        model.newGame(3);

        GameStateDto state = model.getState();
        assertEquals(3, state.size());
        assertEquals(3, state.fields().size());
        assertEquals(0, state.clickCount());
        assertFalse(state.over());
        assertTrue(model.canClick(0, 0));
        assertTrue(state.field(2, 2).isEmpty());
    }

    @Test
    public void theModelMeasuresTheTimeWithItsClock() {
        finishedGame(3);
        now = 9_999; // a játék vége után az idő már nem változik

        assertEquals(3_500, model.getElapsedMillis());
        assertEquals(3_500, model.getState().elapsedMillis());
    }

    @Test
    public void saveScoreSavesTheModelsOwnResult() throws StorageException {
        finishedGame(5);

        model.saveScore(new SaveScoreRequest("  Anna  "));

        assertEquals(1, repository.scores.size());
        HighScore saved = repository.scores.get(0);
        assertEquals("Anna", saved.name());
        assertEquals(5, saved.size());
        assertEquals(3_500, saved.millis());
    }

    @Test
    public void saveScoreBeforeGameOverIsRejectedAndSavesNothing() throws StorageException {
        model.newGame(3);
        model.click(0, 0);
        try {
            model.saveScore(new SaveScoreRequest("Anna"));
            fail("IllegalStateException expected");
        } catch (IllegalStateException expected) {
            assertTrue(repository.scores.isEmpty());
        }
    }

    @Test(expected = IllegalStateException.class)
    public void saveScoreWithoutAnyGameIsRejected() throws StorageException {
        model.saveScore(new SaveScoreRequest("Anna"));
    }

    @Test
    public void theSameGameCannotBeSavedTwice() throws StorageException {
        finishedGame(3);
        model.saveScore(new SaveScoreRequest("Anna"));
        try {
            model.saveScore(new SaveScoreRequest("Bence"));
            fail("IllegalStateException expected");
        } catch (IllegalStateException expected) {
            assertEquals(1, repository.scores.size());
        }
    }

    @Test
    public void newGameResetsTheGameAndTheSavedFlag() throws StorageException {
        finishedGame(3);
        model.saveScore(new SaveScoreRequest("Anna"));

        model.newGame(5);
        assertFalse(model.getState().over());
        assertEquals(5, model.getState().size());

        now = 2_000;
        model.newGame(5);
        now = 2_700;
        playToTheEnd();
        model.saveScore(new SaveScoreRequest("Bence"));

        assertEquals(2, repository.scores.size());
        assertEquals(5, repository.scores.get(1).size());
        assertEquals(700, repository.scores.get(1).millis());
    }

    @Test
    public void topScoresGivesDtosWithRanksForTheSize() throws StorageException {
        finishedGame(3);
        model.saveScore(new SaveScoreRequest("Slow"));
        now = 10_000;
        model.newGame(3);
        now = 10_200;
        playToTheEnd();
        model.saveScore(new SaveScoreRequest("Fast"));
        finishedGame(5);
        model.saveScore(new SaveScoreRequest("Other size"));

        List<HighScoreDto> top = model.topScores(3);

        assertEquals(2, top.size());
        assertEquals(1, top.get(0).rank());
        assertEquals("Fast", top.get(0).name());
        assertEquals(200, top.get(0).millis());
        assertEquals(2, top.get(1).rank());
        assertEquals("Slow", top.get(1).name());
    }

    @Test
    public void topScoresSizeIsDecidedByTheBackend() throws StorageException {
        // Több eredmény, mint amennyi a ranglistán látszik: a kliens nem
        // kérhet többet, a backend TOP_LIMIT-nyit ad.
        for (int i = 0; i < Leaderboard.TOP_LIMIT + 2; i++) {
            finishedGame(1);
            model.saveScore(new SaveScoreRequest("Player" + i));
        }

        assertEquals(Leaderboard.TOP_LIMIT, model.topScores(1).size());
    }

    @Test
    public void invalidNameIsRejectedAndTheGameStaysSavable() throws StorageException {
        finishedGame(3);
        try {
            model.saveScore(new SaveScoreRequest("   "));
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException expected) {
            assertTrue(repository.scores.isEmpty());
        }
        // A rossz név nem "fogyasztja el" a mentést.
        model.saveScore(new SaveScoreRequest("Anna"));
        assertEquals(1, repository.scores.size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullRequestIsRejected() throws StorageException {
        finishedGame(3);
        model.saveScore(null);
    }

    /**
     * Előbb a kérés, aztán az állapot (mint 400 a 409 előtt): rossz név egy
     * befejezetlen játéknál is IllegalArgumentException, nem
     * IllegalStateException.
     */
    @Test
    public void invalidNameIsRejectedBeforeTheGameStateIsChecked() throws StorageException {
        model.newGame(3);
        try {
            model.saveScore(new SaveScoreRequest(" "));
            fail("IllegalArgumentException expected");
        } catch (IllegalArgumentException expected) {
            assertTrue(repository.scores.isEmpty());
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullRequestIsRejectedEvenWithoutAnyGame() throws StorageException {
        model.saveScore(null);
    }

    @Test
    public void getStateReflectsTheClickedFields() {
        model.newGame(3);
        List<Position> changed = model.click(1, 1);

        GameStateDto state = model.getState();
        assertEquals(1, state.clickCount());
        assertEquals(1 + Board.EXTRA_FIELDS, changed.size());
        int rgb = state.field(1, 1).rgb();
        for (Position position : changed) {
            FieldDto field = state.field(position);
            assertEquals(1, field.number());
            assertEquals(rgb, field.rgb());
        }
        int colored = 0;
        for (List<FieldDto> row : state.fields()) {
            for (FieldDto field : row) {
                if (!field.isEmpty()) {
                    colored++;
                }
            }
        }
        assertEquals(changed.size(), colored);
    }

    @Test
    public void getStateIsASnapshotTheBackendDoesNotChange() {
        model.newGame(3);
        GameStateDto before = model.getState();

        model.click(0, 0);

        // A régi pillanatkép a régi állapotot mutatja...
        assertTrue(before.field(0, 0).isEmpty());
        assertEquals(0, before.clickCount());
        // ...az új a mostanit.
        assertFalse(model.getState().field(0, 0).isEmpty());
    }

    @Test
    public void getStateCannotBeModifiedByTheView() {
        model.newGame(3);
        GameStateDto state = model.getState();

        try {
            state.fields().get(0).set(0, new FieldDto(7, 0xFF0000));
            fail("UnsupportedOperationException expected");
        } catch (UnsupportedOperationException expected) {
            // a sor módosíthatatlan
        }
        try {
            state.fields().remove(0);
            fail("UnsupportedOperationException expected");
        } catch (UnsupportedOperationException expected) {
            // a külső lista is
        }
        assertTrue(model.canClick(0, 0));
        assertTrue(model.getState().field(0, 0).isEmpty());
    }

    @Test
    public void gameStateDtoCopiesTheListItIsGiven() {
        List<FieldDto> row = new ArrayList<>(List.of(FieldDto.EMPTY));
        List<List<FieldDto>> fields = new ArrayList<>(List.of(row));
        GameStateDto state = new GameStateDto(1, fields, 0, 0, false);

        row.set(0, new FieldDto(1, 0x00FF00));
        fields.clear();

        assertEquals(1, state.fields().size());
        assertTrue(state.field(0, 0).isEmpty());
    }

    @Test
    public void isValidNameUsesTheLeaderboardRule() {
        assertTrue(ColorClickerModel.isValidName("Anna"));
        assertFalse(ColorClickerModel.isValidName(null));
        assertFalse(ColorClickerModel.isValidName(" "));
        assertFalse(ColorClickerModel.isValidName("x".repeat(ColorClickerModel.MAX_NAME_LENGTH + 1)));
    }

}
