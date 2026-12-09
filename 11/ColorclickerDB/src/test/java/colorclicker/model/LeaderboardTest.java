package colorclicker.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.Test;

/**
 * A ranglista (Leaderboard) tesztjei adatbázis nélkül: a tároló egy
 * memóriabeli lista (InMemoryHighScoreRepository; ld. a 10. heti
 * LeaderboardTest). A backend egészét (játék + ranglista együtt) a
 * ColorClickerModelTest teszteli.
 */
public class LeaderboardTest {

    private final InMemoryHighScoreRepository repository = new InMemoryHighScoreRepository();
    private final Leaderboard leaderboard = new Leaderboard(repository);

    @Test
    public void saveBuildsTheModelWithTheTrimmedName() throws StorageException {
        LocalDateTime before = LocalDateTime.now().withNano(0);

        leaderboard.save("  Anna  ", 10, 12_345);

        assertEquals(1, repository.scores.size());
        HighScore saved = repository.scores.get(0);
        assertEquals("Anna", saved.name());
        assertEquals(10, saved.size());
        assertEquals(12_345, saved.millis());
        assertFalse(saved.createdAt().isBefore(before));
    }

    @Test
    public void bestGivesDtosWithRanksFastestFirstForTheSize() throws StorageException {
        leaderboard.save("Bence", 5, 3000);
        leaderboard.save("Csilla", 5, 1000);
        leaderboard.save("David", 10, 500);

        List<HighScoreDto> best = leaderboard.best(5);

        assertEquals(2, best.size());
        assertEquals(1, best.get(0).rank());
        assertEquals("Csilla", best.get(0).name());
        assertEquals(1000, best.get(0).millis());
        assertEquals(2, best.get(1).rank());
        assertEquals("Bence", best.get(1).name());
    }

    @Test
    public void toDtoCopiesTheModelAndAddsTheRank() {
        LocalDateTime t = LocalDateTime.of(2026, 11, 20, 10, 15, 30);

        assertEquals(new HighScoreDto(3, "Emma", 5, 1234, t), Leaderboard.toDto(3, new HighScore("Emma", 5, 1234, t)));
    }

    @Test
    public void emptyLeaderboardGivesEmptyList() throws StorageException {
        assertTrue(leaderboard.best(5).isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void emptyNameIsRejected() throws StorageException {
        leaderboard.save(" ", 5, 1000);
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidSizeIsRejected() throws StorageException {
        leaderboard.save("Hanna", 0, 1000);
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeTimeIsRejected() throws StorageException {
        leaderboard.save("Hanna", 5, -1);
    }

    @Test
    public void bestIsCutAtTheBackendsTopLimit() throws StorageException {
        for (int i = 1; i <= Leaderboard.TOP_LIMIT + 2; i++) {
            leaderboard.save("Player" + i, 5, i * 1000);
        }

        List<HighScoreDto> best = leaderboard.best(5);

        assertEquals(Leaderboard.TOP_LIMIT, best.size());
        assertEquals(1000, best.get(0).millis());
        assertEquals(Leaderboard.TOP_LIMIT, best.get(Leaderboard.TOP_LIMIT - 1).rank());
    }

    @Test
    public void isValidNameChecksBlankAndLength() {
        assertTrue(Leaderboard.isValidName("Anna"));
        assertFalse(Leaderboard.isValidName(null));
        assertFalse(Leaderboard.isValidName("  "));
        assertFalse(Leaderboard.isValidName("x".repeat(Leaderboard.MAX_NAME_LENGTH + 1)));
    }

}
