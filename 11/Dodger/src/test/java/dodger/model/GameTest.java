package dodger.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;

import dodger.model.FallingObject.Kind;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import org.junit.Test;

/**
 * A modell tesztjei. Nincs bennük Swing: a játék szabályait ablak és
 * billentyűzet nélkül ellenőrizzük.
 *
 * Két eszköz teszi a játékot kiszámíthatóvá:
 * - a Game rögzített magú Random-ot kap (new Random(42));
 * - ahol a véletlen zavarna, a csomagszintű spawn metódussal konkrét
 *   tárgyat teszünk a hajó fölé, és egy olyan Random-ot adunk, ami soha
 *   nem hoz létre új tárgyat (NoSpawn).
 *
 * A Game a ranglista tárolóját is a konstruktorban kapja: itt egy
 * memóriabeli tárolót (InMemoryHighScoreRepository), így a mentés
 * (saveScore) és a ranglista (topScores) is adatbázis nélkül tesztelhető.
 *
 * A tesztek ugyanabban a csomagban vannak, mint a modell, ezért a
 * csomagszintű entitásokat (Ship, FallingObject, getShip, getObjects) is
 * elérik; a felület felé menő pillanatképet (getState) külön teszteljük.
 */
public class GameTest {

    private static final int SEED = 42;

    private final InMemoryHighScoreRepository repository = new InMemoryHighScoreRepository();

    /** Olyan "véletlen", amivel a Game soha nem hoz létre új tárgyat. */
    @SuppressWarnings("serial")
    private static class NoSpawn extends Random {
        @Override
        public double nextDouble() {
            return 1.0; // soha nem kisebb a spawn-valószínűségnél
        }
    }

    private Game quietGame() {
        return new Game(repository, new NoSpawn());
    }

    /** Véget vet a játéknak: minden életet egy-egy aszteroida visz el. */
    private void loseAllLives(Game game) {
        for (int i = 0; i < Game.LIVES; i++) {
            game.spawn(above(game, Kind.ASTEROID, 1));
            game.tick();
        }
    }

    /** Egy játék, amiben a játékos n csillagot kapott el, majd vége lett. */
    private Game finishedGameWithScore(int n) {
        Game game = quietGame();
        for (int i = 0; i < n; i++) {
            game.spawn(above(game, Kind.STAR, 1));
            game.tick();
        }
        loseAllLives(game);
        return game;
    }

    /** Egy tárgy közvetlenül a hajó fölé, ami a következő ütemben eléri. */
    private FallingObject above(Game game, Kind kind, int speed) {
        Ship ship = game.getShip();
        int size = FallingObject.sizeOf(kind);
        return new FallingObject(kind, ship.getX(), ship.getY() - size, speed);
    }

    // ----- Az új játék -----

    @Test
    public void newGameStartsAtTheBottomCenterWithFullLives() {
        Game game = new Game(repository, new Random(SEED));

        assertEquals(Game.LIVES, game.getLives());
        assertEquals(0, game.getScore());
        assertEquals(0, game.getElapsedMillis());
        assertFalse(game.isOver());
        assertTrue(game.getObjects().isEmpty());
        Ship ship = game.getShip();
        assertEquals((Game.WIDTH - Ship.SIZE) / 2, ship.getX());
        assertTrue(ship.getBottom() <= Game.HEIGHT);
    }

    // ----- A hajó mozgása -----

    @Test
    public void shipMovesWhileTheDirectionIsPressed() {
        Game game = quietGame();
        int startX = game.getShip().getX();

        game.press(Direction.LEFT);
        game.tick();
        game.tick();

        assertEquals(startX - 2 * Ship.SPEED, game.getShip().getX());

        game.release(Direction.LEFT);
        game.tick();

        assertEquals(startX - 2 * Ship.SPEED, game.getShip().getX());
    }

    @Test
    public void shipMovesDiagonallyWithTwoDirections() {
        Game game = quietGame();
        int startX = game.getShip().getX();
        int startY = game.getShip().getY();

        game.press(Direction.UP);
        game.press(Direction.RIGHT);
        game.tick();

        assertEquals(startX + Ship.SPEED, game.getShip().getX());
        assertEquals(startY - Ship.SPEED, game.getShip().getY());
    }

    @Test
    public void shipStopsAtTheEdges() {
        Game game = quietGame();
        game.press(Direction.LEFT);
        game.press(Direction.DOWN);

        for (int i = 0; i < 1000; i++) {
            game.tick();
        }

        assertEquals(0, game.getShip().getX());
        assertEquals(Game.HEIGHT - Ship.SIZE, game.getShip().getY());

        game.release(Direction.LEFT);
        game.release(Direction.DOWN);
        game.press(Direction.RIGHT);
        game.press(Direction.UP);
        for (int i = 0; i < 1000; i++) {
            game.tick();
        }

        assertEquals(Game.WIDTH - Ship.SIZE, game.getShip().getX());
        assertEquals(0, game.getShip().getY());
    }

    // ----- A hulló tárgyak -----

    @Test
    public void objectsFallByTheirSpeed() {
        Game game = quietGame();
        FallingObject asteroid = new FallingObject(Kind.ASTEROID, 10, 0, 3);
        game.spawn(asteroid);

        game.tick();

        assertEquals(3, asteroid.getY());
        assertEquals(10, asteroid.getX());
    }

    @Test
    public void objectsLeavingTheFieldDisappear() {
        Game game = quietGame();
        game.spawn(new FallingObject(Kind.STAR, 10, Game.HEIGHT - 1, 1));

        game.tick();

        assertTrue(game.getObjects().isEmpty());
    }

    @Test
    public void randomGameSpawnsObjectsAtTheTopInsideTheField() {
        Game game = new Game(repository, new Random(SEED));

        for (int i = 0; i < 500; i++) {
            game.tick();
        }

        assertFalse(game.getObjects().isEmpty());
        for (FallingObject object : game.getObjects()) {
            assertTrue(object.getX() >= 0 && object.getRight() <= Game.WIDTH);
            assertTrue(object.getSpeed() >= Game.MIN_SPEED && object.getSpeed() <= Game.MAX_SPEED);
        }
    }

    @Test
    public void sameSeedGivesTheSameGame() {
        Game a = new Game(repository, new Random(SEED));
        Game b = new Game(repository, new Random(SEED));

        for (int i = 0; i < 200; i++) {
            a.tick();
            b.tick();
        }

        assertEquals(a.getObjects().size(), b.getObjects().size());
        for (int i = 0; i < a.getObjects().size(); i++) {
            assertEquals(a.getObjects().get(i).getX(), b.getObjects().get(i).getX());
            assertEquals(a.getObjects().get(i).getKind(), b.getObjects().get(i).getKind());
        }
    }

    // ----- Ütközések -----

    @Test
    public void catchingAStarScoresAPoint() {
        Game game = quietGame();
        game.spawn(above(game, Kind.STAR, 1));

        game.tick();

        assertEquals(1, game.getScore());
        assertEquals(Game.LIVES, game.getLives());
        assertTrue("the caught star disappears", game.getObjects().isEmpty());
    }

    @Test
    public void hittingAnAsteroidCostsALife() {
        Game game = quietGame();
        game.spawn(above(game, Kind.ASTEROID, 1));

        game.tick();

        assertEquals(Game.LIVES - 1, game.getLives());
        assertEquals(0, game.getScore());
        assertTrue("the hit asteroid disappears", game.getObjects().isEmpty());
        assertFalse(game.isOver());
    }

    @Test
    public void objectsNextToTheShipDoNotCollide() {
        Game game = quietGame();
        Ship ship = game.getShip();
        // Pontosan a hajó jobb széle mellett, azonos magasságban: nem ér össze.
        game.spawn(new FallingObject(Kind.ASTEROID, ship.getRight(), ship.getY(), 0));

        game.tick();

        assertEquals(Game.LIVES, game.getLives());
        assertEquals(1, game.getObjects().size());
    }

    // ----- A játék vége -----

    @Test
    public void losingAllLivesEndsTheGame() {
        Game game = quietGame();

        for (int i = 0; i < Game.LIVES; i++) {
            game.spawn(above(game, Kind.ASTEROID, 1));
            game.tick();
        }

        assertEquals(0, game.getLives());
        assertTrue(game.isOver());
    }

    @Test
    public void nothingHappensAfterTheGameIsOver() {
        Game game = quietGame();
        for (int i = 0; i < Game.LIVES; i++) {
            game.spawn(above(game, Kind.ASTEROID, 1));
            game.tick();
        }
        long elapsed = game.getElapsedMillis();
        int x = game.getShip().getX();
        game.spawn(above(game, Kind.STAR, 1));
        game.press(Direction.LEFT);

        game.tick();

        assertEquals(elapsed, game.getElapsedMillis());
        assertEquals(x, game.getShip().getX());
        assertEquals(0, game.getScore());
        assertEquals(1, game.getObjects().size());
    }

    // ----- Az idő -----

    @Test
    public void elapsedTimeIsCountedInTicks() {
        Game game = quietGame();

        for (int i = 0; i < 50; i++) {
            game.tick();
        }

        assertEquals(50L * Game.TICK_MS, game.getElapsedMillis());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void theObjectListCannotBeModifiedFromOutside() {
        quietGame().getObjects().add(new FallingObject(Kind.STAR, 0, 0, 1));
    }

    // ----- Új játék ugyanabban a modellben -----

    @Test
    public void newGameResetsTheState() {
        Game game = quietGame();
        Ship oldShip = game.getShip();
        game.press(Direction.LEFT);
        game.spawn(above(game, Kind.STAR, 0));
        loseAllLives(game);

        game.newGame();

        assertFalse(game.isOver());
        assertEquals(Game.LIVES, game.getLives());
        assertEquals(0, game.getScore());
        assertEquals(0, game.getElapsedMillis());
        assertTrue(game.getObjects().isEmpty());
        assertEquals((Game.WIDTH - Ship.SIZE) / 2, game.getShip().getX());
        assertNotSame("a new ship", oldShip, game.getShip());
        int x = game.getShip().getX();
        game.tick();
        assertEquals("the pressed keys are forgotten", x, game.getShip().getX());
    }

    // ----- A ranglista a modellen keresztül -----

    @Test
    public void saveScoreSavesTheResultOfTheFinishedGame() throws StorageException {
        Game game = finishedGameWithScore(2);
        LocalDateTime before = LocalDateTime.now().withNano(0);

        game.saveScore(new SaveScoreRequest("  Anna  "));

        assertEquals(1, repository.scores.size());
        HighScore saved = repository.scores.get(0);
        assertEquals("Anna", saved.name());
        assertEquals(2, saved.score());
        assertFalse(saved.createdAt().isBefore(before));
    }

    @Test
    public void saveScoreBeforeTheEndIsRejectedAndSavesNothing() throws StorageException {
        Game game = quietGame();
        game.spawn(above(game, Kind.STAR, 1));
        game.tick();

        try {
            game.saveScore(new SaveScoreRequest("Anna"));
            fail("expected IllegalStateException");
        } catch (IllegalStateException e) {
            // várt
        }

        assertTrue(repository.scores.isEmpty());
    }

    @Test
    public void theSameGameCannotBeSavedTwice() throws StorageException {
        Game game = finishedGameWithScore(1);
        game.saveScore(new SaveScoreRequest("Anna"));

        try {
            game.saveScore(new SaveScoreRequest("Bence"));
            fail("expected IllegalStateException");
        } catch (IllegalStateException e) {
            // várt
        }

        assertEquals(1, repository.scores.size());
    }

    @Test
    public void afterNewGameTheNewResultCanBeSaved() throws StorageException {
        Game game = finishedGameWithScore(1);
        game.saveScore(new SaveScoreRequest("Anna"));

        game.newGame();
        game.spawn(above(game, Kind.STAR, 1));
        game.tick();
        game.spawn(above(game, Kind.STAR, 1));
        game.tick();
        loseAllLives(game);
        game.saveScore(new SaveScoreRequest("Bence"));

        assertEquals(2, repository.scores.size());
        assertEquals("Bence", repository.scores.get(1).name());
        assertEquals(2, repository.scores.get(1).score());
    }

    @Test
    public void invalidNameIsRejectedAndTheGameCanStillBeSaved() throws StorageException {
        Game game = finishedGameWithScore(1);

        try {
            game.saveScore(new SaveScoreRequest("   "));
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            // várt
        }
        assertTrue(repository.scores.isEmpty());

        game.saveScore(new SaveScoreRequest("Anna"));
        assertEquals(1, repository.scores.size());
    }

    @Test
    public void topScoresGivesDtosWithRanksFromTheLeaderboard() throws StorageException {
        Game game = finishedGameWithScore(1);
        game.saveScore(new SaveScoreRequest("Anna"));
        game.newGame();
        loseAllLives(game);
        game.saveScore(new SaveScoreRequest("Bence"));
        game.newGame();
        game.spawn(above(game, Kind.STAR, 1));
        game.tick();
        game.spawn(above(game, Kind.STAR, 1));
        game.tick();
        loseAllLives(game);
        game.saveScore(new SaveScoreRequest("Csilla"));

        List<HighScoreDto> top = game.topScores();

        assertEquals(3, top.size());
        assertEquals(1, top.get(0).rank());
        assertEquals("Csilla", top.get(0).name());
        assertEquals(2, top.get(0).score());
        assertEquals(2, top.get(1).rank());
        assertEquals("Anna", top.get(1).name());
        assertEquals(3, top.get(2).rank());
        assertEquals("Bence", top.get(2).name());
    }

    @Test
    public void topScoresGivesAtMostTheBackendsLimit() throws StorageException {
        // A lista hosszát a backend szabja meg (TOP_LIMIT), nem a hívó.
        for (int i = 0; i < Leaderboard.TOP_LIMIT + 2; i++) {
            repository.save(new HighScore("Player" + i, i, LocalDateTime.now()));
        }

        List<HighScoreDto> top = quietGame().topScores();

        assertEquals(Leaderboard.TOP_LIMIT, top.size());
        assertEquals(Leaderboard.TOP_LIMIT + 1, top.get(0).score());
    }

    @Test
    public void invalidNameIsRejectedBeforeTheStateIsChecked() throws StorageException {
        // Előbb a kérés ellenőrzése (400-as jellegű hiba), utána az állapoté
        // (409-es jellegű): a rossz név akkor is IllegalArgumentException,
        // ha a játéknak még nincs vége.
        Game game = quietGame();

        try {
            game.saveScore(new SaveScoreRequest("   "));
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            // várt
        }

        assertTrue(repository.scores.isEmpty());
    }

    @Test
    public void isValidNameAndMaxLengthComeFromTheLeaderboard() {
        assertEquals(Leaderboard.MAX_NAME_LENGTH, Game.MAX_NAME_LENGTH);
        assertTrue(Game.isValidName(" Anna "));
        assertTrue(Game.isValidName("x".repeat(Game.MAX_NAME_LENGTH)));
        assertFalse(Game.isValidName(null));
        assertFalse(Game.isValidName("  "));
        assertFalse(Game.isValidName("x".repeat(Game.MAX_NAME_LENGTH + 1)));
    }

    // ----- A pillanatkép a felületnek (GameStateDto) -----

    @Test
    public void stateReflectsTheGame() {
        Game game = quietGame();
        game.spawn(above(game, Kind.STAR, 1));
        game.tick();                                   // +1 pont
        game.spawn(new FallingObject(Kind.ASTEROID, 10, 20, 2));
        game.spawn(new FallingObject(Kind.STAR, 100, 30, 3));

        GameStateDto state = game.getState();

        Ship ship = game.getShip();
        assertEquals(new GameStateDto.SpriteDto(GameStateDto.Kind.SHIP,
                ship.getX(), ship.getY(), Ship.SIZE, Ship.SIZE), state.ship());
        assertEquals(List.of(
                new GameStateDto.SpriteDto(GameStateDto.Kind.ASTEROID, 10, 20,
                        FallingObject.ASTEROID_SIZE, FallingObject.ASTEROID_SIZE),
                new GameStateDto.SpriteDto(GameStateDto.Kind.STAR, 100, 30,
                        FallingObject.STAR_SIZE, FallingObject.STAR_SIZE)),
                state.objects());
        assertEquals(1, state.score());
        assertEquals(Game.LIVES, state.lives());
        assertEquals(Game.TICK_MS, state.elapsedMillis());
        assertFalse(state.over());

        loseAllLives(game);
        assertTrue(game.getState().over());
        assertEquals(0, game.getState().lives());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void theStateObjectListCannotBeModified() {
        Game game = quietGame();
        game.spawn(new FallingObject(Kind.STAR, 10, 20, 1));

        game.getState().objects().clear();
    }

    @Test
    public void theStateIsASnapshotThatDoesNotChangeWithTheGame() {
        Game game = quietGame();
        game.spawn(new FallingObject(Kind.STAR, 10, 20, 1));
        GameStateDto before = game.getState();

        game.press(Direction.LEFT);
        game.tick();
        game.spawn(new FallingObject(Kind.ASTEROID, 50, 0, 1));

        assertEquals(1, before.objects().size());
        assertEquals(20, before.objects().get(0).y());
        assertEquals((Game.WIDTH - Ship.SIZE) / 2, before.ship().x());
        assertEquals(0, before.elapsedMillis());
        assertEquals(2, game.getState().objects().size());
    }

    @Test
    public void theDtoCopiesTheListItGets() {
        List<GameStateDto.SpriteDto> list = new java.util.ArrayList<>();
        list.add(new GameStateDto.SpriteDto(GameStateDto.Kind.STAR, 0, 0, 1, 1));
        GameStateDto state = new GameStateDto(
                new GameStateDto.SpriteDto(GameStateDto.Kind.SHIP, 0, 0, 1, 1), list, 0, 1, 0, false);

        list.clear();

        assertEquals(1, state.objects().size());
    }

    @Test
    public void nullSaveRequestIsRejected() throws StorageException {
        Game game = finishedGameWithScore(1);

        try {
            game.saveScore(null);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            // várt
        }

        assertTrue(repository.scores.isEmpty());
    }

}
