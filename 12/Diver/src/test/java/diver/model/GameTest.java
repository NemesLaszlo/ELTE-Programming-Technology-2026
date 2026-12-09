package diver.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/**
 * A modell tesztjei. Nincs bennük Swing és adatbázis: a játék szabályait
 * kis, kézzel megadott pályákon ellenőrizzük. A pálya szövegként van a
 * tesztben, így azonnal látszik, mit vizsgálunk.
 *
 * A Game konstruktora a ranglista tárolóját is kéri: itt egy memóriabeli
 * lista (InMemoryHighScoreRepository), így a mentést (saveScore) és a
 * lekérdezést (topScores) is adatbázis nélkül ellenőrizzük.
 *
 * A szabályok tesztjei a csomagszintű lekérdezőket használják (getDiver,
 * getTile, getSharks...); azt, hogy a nézet ugyanezt látja-e, a getState
 * tesztjei ellenőrzik (a pillanatkép és a változhatatlansága).
 */
public class GameTest {

    /** A ranglista tárolója: minden teszt sajátot kap (új tesztobjektum). */
    private final InMemoryHighScoreRepository repository = new InMemoryHighScoreRepository();

    /** Egy cápa nélküli pálya: a búvár mozgásához és a gyöngyökhöz. */
    private static final Level OPEN = Level.parse(List.of(
            "######",
            "#D.P.#",
            "#.#..#",
            "#P..P#",
            "######"));

    private Game game(String... lines) {
        return new Game(repository, List.of(Level.parse(List.of(lines))));
    }

    /** Ennyi ütem, hogy a cápák egyet lépjenek. */
    private static void sharkStep(Game game) {
        for (int i = 0; i < Game.SHARK_PERIOD; i++) {
            game.tick();
        }
    }

    // ----- Az új játék -----

    @Test
    public void newGameStartsOnTheFirstLevelWithFullLives() {
        Game game = new Game(repository, List.of(OPEN));

        assertEquals(1, game.getLevelNumber());
        assertEquals(1, game.getLevelCount());
        assertEquals(new Position(1, 1), game.getDiver());
        assertEquals(Game.LIVES, game.getLives());
        assertEquals(0, game.getScore());
        assertEquals(3, game.getPearlsLeft());
        assertEquals(0, game.getElapsedMillis());
        assertFalse(game.isOver());
        assertTrue(game.getSharks().isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void atLeastOneLevelIsRequired() {
        new Game(repository, List.of());
    }

    @Test
    public void builtInLevelsGameStartsOnLevelOne() {
        Game game = new Game(repository);

        assertEquals(1, game.getLevelNumber());
        assertEquals(Level.LEVEL_COUNT, game.getLevelCount());
        assertEquals(Level.load(1).getStart(), game.getDiver());
    }

    // ----- A búvár mozgása -----

    @Test
    public void diverMovesIntoWater() {
        Game game = new Game(repository, List.of(OPEN));

        assertTrue(game.move(Direction.RIGHT));
        assertEquals(new Position(1, 2), game.getDiver());
        assertTrue(game.move(Direction.LEFT));
        assertTrue(game.move(Direction.DOWN));
        assertTrue(game.move(Direction.DOWN));
        assertEquals(new Position(3, 1), game.getDiver());
    }

    @Test
    public void rocksAndTheEdgeBlockTheDiver() {
        Game game = new Game(repository, List.of(OPEN));

        assertFalse(game.move(Direction.UP));       // szikla (a keret)
        assertFalse(game.move(Direction.LEFT));
        assertEquals(new Position(1, 1), game.getDiver());

        game.move(Direction.RIGHT);
        assertFalse(game.move(Direction.DOWN));     // (2, 2) szikla
        assertEquals(new Position(1, 2), game.getDiver());
    }

    @Test
    public void edgeWithoutRocksBlocksTheDiver() {
        Game game = game(
                "D.P",
                "...");

        assertFalse(game.move(Direction.UP));
        assertFalse(game.move(Direction.LEFT));
        assertEquals(new Position(0, 0), game.getDiver());
    }

    // ----- Gyöngyök -----

    @Test
    public void steppingOnAPearlCollectsIt() {
        Game game = new Game(repository, List.of(OPEN));

        game.move(Direction.RIGHT);
        game.move(Direction.RIGHT);                 // (1, 3): gyöngy

        assertEquals(1, game.getScore());
        assertEquals(2, game.getPearlsLeft());
        assertEquals(Tile.WATER, game.getTile(new Position(1, 3)));
        // A Level maga nem változott.
        assertEquals(Tile.PEARL, OPEN.getTile(new Position(1, 3)));
    }

    @Test
    public void collectingAllPearlsStartsTheNextLevel() {
        Level second = Level.parse(List.of(
                "####",
                "#.D#",
                "#P.#",
                "####"));
        Game game = new Game(repository, List.of(Level.parse(List.of("DP")), second));

        game.move(Direction.RIGHT);

        assertEquals(2, game.getLevelNumber());
        assertEquals(1, game.getScore());
        assertEquals(1, game.getPearlsLeft());
        assertEquals(new Position(1, 2), game.getDiver());
        assertEquals(Game.LIVES, game.getLives());
    }

    @Test
    public void afterTheLastLevelTheFirstComesAgain() {
        Game game = new Game(repository, List.of(Level.parse(List.of("DP"))));

        game.move(Direction.RIGHT);

        assertEquals(1, game.getLevelNumber());
        assertEquals(1, game.getScore());
        assertEquals(1, game.getPearlsLeft());
        assertEquals(new Position(0, 0), game.getDiver());
        assertEquals(Tile.PEARL, game.getTile(new Position(0, 1)));
    }

    // ----- A cápák -----

    @Test
    public void sharksMoveEveryPeriod() {
        Game game = game(
                "#####",
                "#H..#",
                "#..P#",
                "##D##",
                "#####");
        Shark shark = game.getSharks().get(0);

        for (int i = 0; i < Game.SHARK_PERIOD - 1; i++) {
            game.tick();
        }
        assertEquals(new Position(1, 1), shark.getPosition());

        game.tick();
        assertEquals(new Position(1, 2), shark.getPosition());
        assertEquals(Direction.RIGHT, shark.getDirection());
    }

    @Test
    public void sharkTurnsAroundAtARock() {
        Game game = game(
                "#####",
                "#.H.#",
                "#...#",
                "#D.P#",
                "#####");
        Shark shark = game.getSharks().get(0);

        sharkStep(game);
        assertEquals(new Position(1, 3), shark.getPosition());
        sharkStep(game);                            // a szikla előtt: megfordul, nem lép
        assertEquals(new Position(1, 3), shark.getPosition());
        assertEquals(Direction.LEFT, shark.getDirection());
        sharkStep(game);
        assertEquals(new Position(1, 2), shark.getPosition());
    }

    @Test
    public void sharkTurnsAroundAtTheEdge() {
        Game game = game(
                "V..",
                "...",
                ".DP");
        Shark shark = game.getSharks().get(0);

        sharkStep(game);
        sharkStep(game);
        assertEquals(new Position(2, 0), shark.getPosition());
        sharkStep(game);                            // a széle: megfordul
        assertEquals(Direction.UP, shark.getDirection());
        assertEquals(new Position(2, 0), shark.getPosition());
    }

    @Test
    public void sharkPassesOverPearls() {
        Game game = game(
                "#####",
                "#HP.#",
                "##D##",
                "#####");

        sharkStep(game);

        assertEquals(new Position(1, 2), game.getSharks().get(0).getPosition());
        assertEquals(Tile.PEARL, game.getTile(new Position(1, 2)));
        assertEquals(1, game.getPearlsLeft());
    }

    // ----- Elkapás -----

    @Test
    public void walkingInFrontOfASharkCostsALifeAndRespawns() {
        Game game = game(
                "#####",
                "#D..#",
                "#.H.#",
                "#.P.#",
                "#####");
        // A cápa (2, 2) jobbra néz: a (2, 3) mezőt látja.
        game.move(Direction.RIGHT);
        game.move(Direction.RIGHT);                 // (1, 3): biztonságos
        assertEquals(Game.LIVES, game.getLives());

        game.move(Direction.DOWN);                  // (2, 3): a cápa előtt

        assertEquals(Game.LIVES - 1, game.getLives());
        assertEquals(new Position(1, 1), game.getDiver());
        assertFalse(game.isOver());
    }

    @Test
    public void sharkMovingNextToTheDiverCatchesIt() {
        Game game = game(
                "#####",
                "#H.D#",
                "#..P#",
                "#####");
        // A cápa (1, 1) → (1, 2): előtte a (1, 3), ahol a búvár áll.
        sharkStep(game);

        assertEquals(Game.LIVES - 1, game.getLives());
        assertEquals(new Position(1, 3), game.getDiver());    // a kezdőhely
    }

    @Test
    public void sharkDoesNotSeeThroughRocks() {
        Game game = game(
                "#####",
                "#H#D#",
                "#..P#",
                "#####");

        sharkStep(game);                            // a szikla miatt megfordul

        assertEquals(Game.LIVES, game.getLives());
    }

    @Test
    public void sharkDoesNotSeeSideways() {
        Game game = game(
                "#####",
                "#D..#",
                "#H..#",
                "#.P.#",
                "#####");
        // A cápa (2, 1) jobbra néz; a búvár (1, 1) fölötte van.
        assertEquals(Game.LIVES, game.getLives());

        game.move(Direction.RIGHT);                 // (1, 2): a cápa fölött átlósan
        assertEquals(Game.LIVES, game.getLives());
    }

    @Test
    public void losingAllLivesEndsTheGame() {
        Game game = game(
                "#####",
                "#D..#",
                "#.H.#",
                "#.P.#",
                "#####");

        for (int i = 0; i < Game.LIVES; i++) {
            game.move(Direction.RIGHT);
            game.move(Direction.RIGHT);
            game.move(Direction.DOWN);              // a cápa elé
        }

        assertEquals(0, game.getLives());
        assertTrue(game.isOver());
    }

    @Test
    public void nothingHappensAfterTheGameIsOver() {
        Game game = game(
                "#####",
                "#D..#",
                "#.H.#",
                "#.P.#",
                "#####");
        for (int i = 0; i < Game.LIVES; i++) {
            game.move(Direction.RIGHT);
            game.move(Direction.RIGHT);
            game.move(Direction.DOWN);
        }
        long elapsed = game.getElapsedMillis();
        Position sharkPosition = game.getSharks().get(0).getPosition();

        assertFalse(game.move(Direction.RIGHT));
        sharkStep(game);

        assertEquals(new Position(1, 1), game.getDiver());
        assertEquals(elapsed, game.getElapsedMillis());
        assertEquals(sharkPosition, game.getSharks().get(0).getPosition());
    }

    // ----- Az idő -----

    @Test
    public void elapsedTimeIsCountedInTicks() {
        Game game = new Game(repository, List.of(OPEN));

        for (int i = 0; i < 40; i++) {
            game.tick();
        }

        assertEquals(40L * Game.TICK_MS, game.getElapsedMillis());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void theSharkListCannotBeModifiedFromOutside() {
        new Game(repository, List.of(OPEN)).getSharks().add(new Shark(new Position(0, 0), Direction.UP));
    }

    // ----- A ranglista: mentés és lekérdezés a modellen át -----

    /**
     * Elveszíti az összes életet: háromszor a cápa elé lép. A pályán (ld.
     * finishedGameWithTwoPearls) a búvár az (1, 1)-en indul, a cápa a
     * (2, 2)-n jobbra néz, és a (2, 3) mezőt látja.
     */
    private static void loseAllLives(Game game) {
        for (int i = 0; i < Game.LIVES; i++) {
            game.move(Direction.RIGHT);
            game.move(Direction.RIGHT);
            game.move(Direction.DOWN);              // a cápa elé
        }
    }

    /**
     * Egy befejezett játék 2 ponttal: a búvár a cápa mögött lemegy, felveszi
     * a két gyöngyöt (ezzel a pálya újraindul), majd elveszíti az életeit.
     */
    private Game finishedGameWithTwoPearls() {
        Game game = game(
                "#####",
                "#D..#",
                "#.H.#",
                "#.PP#",
                "#####");
        game.move(Direction.DOWN);                  // (2, 1): a cápa mögött
        game.move(Direction.DOWN);
        game.move(Direction.RIGHT);                 // gyöngy
        game.move(Direction.RIGHT);                 // gyöngy: a pálya újraindul
        loseAllLives(game);
        assertTrue(game.isOver());
        assertEquals(2, game.getScore());
        return game;
    }

    @Test
    public void saveScoreAfterGameOverSavesTheModelsOwnResult() throws StorageException {
        Game game = finishedGameWithTwoPearls();

        game.saveScore(new SaveScoreRequest("  Anna  "));

        assertEquals(1, repository.scores().size());
        HighScore saved = repository.scores().get(0);
        assertEquals("Anna", saved.name());
        assertEquals(2, saved.score());
    }

    @Test
    public void saveScoreBeforeGameOverIsRejectedAndNothingIsSaved() {
        Game game = new Game(repository, List.of(OPEN));

        assertThrows(IllegalStateException.class, () -> game.saveScore(new SaveScoreRequest("Anna")));
        assertTrue(repository.scores().isEmpty());
    }

    @Test
    public void theSameGameCannotBeSavedTwice() throws StorageException {
        Game game = finishedGameWithTwoPearls();
        game.saveScore(new SaveScoreRequest("Anna"));

        assertThrows(IllegalStateException.class, () -> game.saveScore(new SaveScoreRequest("Bence")));
        assertEquals(1, repository.scores().size());
    }

    @Test
    public void nullRequestIsRejected() {
        Game game = finishedGameWithTwoPearls();

        assertThrows(IllegalArgumentException.class, () -> game.saveScore(null));
        assertTrue(repository.scores().isEmpty());
    }

    @Test
    public void invalidRequestIsRejectedBeforeTheStateIsChecked() {
        // Előbb a kérés ellenőrzése (400-as jellegű hiba), utána az állapoté
        // (409-es jellegű): a rossz kérés akkor is IllegalArgumentException,
        // ha a játéknak még nincs vége.
        Game game = new Game(repository, List.of(OPEN));

        assertThrows(IllegalArgumentException.class, () -> game.saveScore(new SaveScoreRequest("   ")));
        assertThrows(IllegalArgumentException.class, () -> game.saveScore(null));
        assertTrue(repository.scores().isEmpty());
    }

    @Test
    public void invalidNameIsRejectedAndTheGameCanStillBeSaved() throws StorageException {
        Game game = finishedGameWithTwoPearls();

        assertThrows(IllegalArgumentException.class, () -> game.saveScore(new SaveScoreRequest("   ")));
        assertThrows(IllegalArgumentException.class, () -> game.saveScore(new SaveScoreRequest(null)));
        assertThrows(IllegalArgumentException.class,
                () -> game.saveScore(new SaveScoreRequest("x".repeat(Game.MAX_NAME_LENGTH + 1))));
        assertTrue(repository.scores().isEmpty());

        game.saveScore(new SaveScoreRequest("Anna"));  // a rossz név nem "használta el" a mentést
        assertEquals(1, repository.scores().size());
    }

    @Test
    public void newGameResetsTheStateAndANewResultCanBeSaved() throws StorageException {
        Game game = finishedGameWithTwoPearls();
        game.saveScore(new SaveScoreRequest("Anna"));

        game.newGame();

        assertFalse(game.isOver());
        assertEquals(1, game.getLevelNumber());
        assertEquals(Game.LIVES, game.getLives());
        assertEquals(0, game.getScore());
        assertEquals(0, game.getElapsedMillis());
        assertEquals(2, game.getPearlsLeft());
        assertEquals(new Position(1, 1), game.getDiver());

        loseAllLives(game);
        game.saveScore(new SaveScoreRequest("Bence"));

        assertEquals(2, repository.scores().size());
        assertEquals("Bence", repository.scores().get(1).name());
        assertEquals(0, repository.scores().get(1).score());
    }

    @Test
    public void newGameRestoresTheSharksAndTheCollectedPearls() {
        Game game = game(
                "#####",
                "#H..#",
                "#D.P#",
                "#..P#",
                "#####");
        game.move(Direction.RIGHT);
        game.move(Direction.RIGHT);                 // (2, 3): gyöngy
        sharkStep(game);

        game.newGame();

        assertEquals(Tile.PEARL, game.getTile(new Position(2, 3)));
        assertEquals(new Position(1, 1), game.getSharks().get(0).getPosition());
        assertEquals(Direction.RIGHT, game.getSharks().get(0).getDirection());
    }

    @Test
    public void topScoresGivesDtosWithRanksBestFirst() throws StorageException {
        LocalDateTime t = LocalDateTime.of(2026, 11, 20, 10, 15, 30);
        repository.save(new HighScore("Csilla", 5, t));
        Game game = finishedGameWithTwoPearls();
        game.saveScore(new SaveScoreRequest("Anna"));

        List<HighScoreDto> top = game.topScores();

        assertEquals(2, top.size());
        assertEquals(new HighScoreDto(1, "Csilla", 5, t), top.get(0));
        assertEquals(2, top.get(1).rank());
        assertEquals("Anna", top.get(1).name());
        assertEquals(2, top.get(1).score());
    }

    @Test
    public void topScoresGivesAtMostTheBackendsLimit() throws StorageException {
        // A lista hosszát a backend szabja meg (TOP_LIMIT), nem a hívó.
        LocalDateTime t = LocalDateTime.of(2026, 11, 20, 10, 15, 30);
        for (int i = 0; i < Leaderboard.TOP_LIMIT + 2; i++) {
            repository.save(new HighScore("Player" + i, i, t));
        }

        List<HighScoreDto> top = new Game(repository, List.of(OPEN)).topScores();

        assertEquals(Leaderboard.TOP_LIMIT, top.size());
        assertEquals(Leaderboard.TOP_LIMIT + 1, top.get(0).score());
    }

    @Test
    public void isValidNameFollowsTheLeaderboardRule() {
        assertEquals(Leaderboard.MAX_NAME_LENGTH, Game.MAX_NAME_LENGTH);
        assertTrue(Game.isValidName(" Anna "));
        assertTrue(Game.isValidName("x".repeat(Game.MAX_NAME_LENGTH)));
        assertFalse(Game.isValidName(null));
        assertFalse(Game.isValidName("   "));
        assertFalse(Game.isValidName("x".repeat(Game.MAX_NAME_LENGTH + 1)));
    }

    // ----- Az állapot pillanatképe (GameStateDto) -----

    @Test
    public void getStateReflectsTheGame() {
        Game game = game(
                "#####",
                "#H..#",
                "#D.P#",
                "#..P#",
                "#####");
        game.move(Direction.RIGHT);
        game.move(Direction.RIGHT);                 // (2, 3): gyöngy
        game.tick();

        GameStateDto state = game.getState();

        assertEquals(5, state.rows());
        assertEquals(5, state.cols());
        assertEquals(Tile.WATER, state.tileAt(new Position(2, 3)));    // felvett gyöngy
        assertEquals(Tile.PEARL, state.tileAt(new Position(3, 3)));
        assertEquals(Tile.ROCK, state.tileAt(new Position(0, 0)));
        assertEquals(new Position(2, 3), state.diver());
        assertEquals(1, state.levelNumber());
        assertEquals(1, state.levelCount());
        assertEquals(1, state.pearlsLeft());
        assertEquals(Game.LIVES, state.lives());
        assertEquals(1, state.score());
        assertEquals(Game.TICK_MS, state.elapsedMillis());
        assertFalse(state.over());
        assertEquals(1, state.sharks().size());
        GameStateDto.SharkDto shark = state.sharks().get(0);
        assertEquals(new Position(1, 1), shark.position());
        assertEquals(Direction.RIGHT, shark.direction());
        assertEquals(List.of(new Position(1, 2)), shark.vision());
    }

    @Test
    public void sharkVisionInTheStateStopsAtRocks() {
        Game game = game(
                "#####",
                "#H#D#",
                "#..P#",
                "#####");

        assertTrue(game.getState().sharks().get(0).vision().isEmpty());
    }

    @Test
    public void getStateShowsTheEndOfTheGame() {
        Game game = finishedGameWithTwoPearls();

        GameStateDto state = game.getState();

        assertTrue(state.over());
        assertEquals(0, state.lives());
        assertEquals(2, state.score());
    }

    @Test
    public void theStateIsASnapshotThatDoesNotChangeWithTheGame() {
        Game game = new Game(repository, List.of(OPEN));
        GameStateDto before = game.getState();

        game.move(Direction.RIGHT);
        game.move(Direction.RIGHT);                 // gyöngy

        assertEquals(new Position(1, 1), before.diver());
        assertEquals(0, before.score());
        assertEquals(Tile.PEARL, before.tileAt(new Position(1, 3)));
        assertEquals(1, game.getState().score());
    }

    @Test
    public void theStateCannotBeModified() {
        Game game = game(
                "#####",
                "#H..#",
                "#D.P#",
                "#####");
        GameStateDto state = game.getState();

        assertThrows(UnsupportedOperationException.class, () -> state.tiles().get(2).set(3, Tile.WATER));
        assertThrows(UnsupportedOperationException.class, () -> state.tiles().remove(0));
        assertThrows(UnsupportedOperationException.class, () -> state.sharks().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> state.sharks().get(0).vision().add(new Position(2, 2)));
        // A játék állapota sem változott.
        assertEquals(Tile.PEARL, game.getTile(new Position(2, 3)));
        assertEquals(1, game.getSharks().size());
    }

    @Test
    public void theStateCopiesTheListsItIsGiven() {
        List<Tile> row = new ArrayList<>(List.of(Tile.WATER, Tile.PEARL));
        List<List<Tile>> tiles = new ArrayList<>(List.of(row));
        GameStateDto state = new GameStateDto(tiles, new Position(0, 0), List.of(), 1, 1, 1, 3, 0, 0, false);

        row.set(1, Tile.ROCK);
        tiles.clear();

        assertEquals(1, state.rows());
        assertEquals(Tile.PEARL, state.tileAt(new Position(0, 1)));
    }

}
