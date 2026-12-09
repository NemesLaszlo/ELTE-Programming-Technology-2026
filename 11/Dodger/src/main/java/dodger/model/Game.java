package dodger.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * A Dodger játék MODELLJE: a játéktér, a hajó, a hulló tárgyak, az életek,
 * a pontszám és az idő, és minden szabály.
 *
 * A játék ütemekben (tick) halad: a nézet Timer-e TICK_MS
 * ezredmásodpercenként meghívja a tick metódust, ami egy ütemnyit léptet
 * mindent. Az idő is ütemekben van mérve (ticks × TICK_MS), ezért a modell
 * ideje nem függ a rendszerórától: a tesztben "eltelik" az idő, ha
 * meghívjuk a tick-et.
 *
 * A billentyűzetet a modell nem ismeri: a nézet irányokat jelez be
 * (press / release), és a tick minden lenyomva tartott irányba lépteti a
 * hajót. Így a hajó addig megy, amíg a billentyűt nyomják, és átlósan is
 * tud menni (W + D).
 *
 * A szabályok:
 * - a hajó a játéktér alján indul, és nem hagyhatja el a játékteret;
 * - felülről véletlen helyen és sebességgel aszteroidák és csillagok esnek;
 *   az aszteroidák idővel egyre sűrűbben jönnek;
 * - csillag elkapása: +1 pont, a csillag eltűnik;
 * - aszteroida eltalálja a hajót: -1 élet, az aszteroida eltűnik;
 * - 0 élettel vége a játéknak; utána a tick már nem csinál semmit;
 * - a játéktér alján kiment tárgyak eltűnnek.
 *
 * A véletlent a konstruktor kapja: a tesztek rögzített maggal adják, vagy
 * egyáltalán nem bízzák a véletlenre, hanem a spawn metódussal konkrét
 * tárgyat tesznek a játéktérre.
 *
 * A Game a BACKEND EGYETLEN BEJÁRATA a nézet felé: a játék mellett a
 * ranglistát is ő kezeli. A konstruktor a tárolót (HighScoreRepository)
 * kapja, és belül egy Leaderboardot épít rá; a nézet csak a Game-et ismeri.
 *
 * A határ olyan, mint egy éles alkalmazás API-ja: BEFELÉ parancsok jönnek,
 * KIFELÉ csak DTO-k mennek.
 * - Parancsok: press / release (Direction), tick, newGame, és a játék végén
 *   saveScore(SaveScoreRequest), amiben CSAK a név van: a pontszámot a
 *   modell a saját, befejezett játékából veszi, így a nézet nem tud
 *   "kitalált" eredményt menteni, és nem kell tudnia, mi kerül a táblába.
 * - DTO-k: getState() a játék változtathatatlan pillanatképe
 *   (GameStateDto), topScores() a ranglista (HighScoreDto-k). A lista
 *   hosszát a backend szabja meg (Leaderboard.TOP_LIMIT), nem a nézet.
 * A modell objektumai (Ship, FallingObject, HighScore, Leaderboard)
 * csomagszintűek: a nézet nem látja, így nem is módosíthatja őket.
 * A név ellenőrzéséhez az isValidName / MAX_NAME_LENGTH is itt van.
 *
 * MINIMÁLIS PUBLIKUS API: csak az publikus, amire a nézetnek (és a
 * main-nek) tényleg szüksége van: a konstruktor, a parancsok, a getState,
 * a saveScore, a topScores, az isValidName, a MAX_NAME_LENGTH és a
 * változtathatatlan beállítások. A lekérdező getterek (getLives,
 * getScore, getElapsedMillis, isOver, getShip, getObjects) csomagszintűek:
 * a nézet mindezt a pillanatképből kapja, a getterek csak a teszteknek
 * kellenek. Ami nem publikus, azt később szabadon átírhatjuk, mert
 * biztosan senki nem épít rá kívülről. A Direction enum viszont publikus
 * marad: egy változtathatatlan értéktípus nyugodtan része lehet az API
 * szerződésének (parancs paramétere), ahogy a DTO-k is.
 *
 * A WIDTH, HEIGHT, TICK_MS, LIVES publikus konstansok maradnak: ezek nem
 * állapotok, hanem a játék rögzített beállításai, és a nézetnek már az
 * első pillanatkép előtt kellenek (az ablak mérete, a Timer üteme).
 * Változtathatatlanok (static final int), tehát a nézet nem ronthat el
 * velük semmit.
 * Miért így? Mert ha a nézetet lecseréljük (konzolra, webre), a játék
 * szabályai és a ranglista mentése együtt maradnak a backendben, és az új
 * felületnek nem kell újra összekötnie őket.
 *
 * A Game hosszú életű: a program egy példányt használ, egy új játék a
 * newGame() hívással indul (nem new Game()-mel). Így a nézetnek egyetlen
 * hivatkozása van a modellre, amit soha nem kell cserélnie.
 */
public class Game {

    /** A játéktér mérete képpontban. */
    public static final int WIDTH = 600;
    public static final int HEIGHT = 400;
    /** Egy ütem hossza ezredmásodpercben (50 ütem / mp). */
    public static final int TICK_MS = 20;
    /** Ennyi élettel indul a játék. */
    public static final int LIVES = 3;

    /** Egy ütemben ekkora eséllyel jön új csillag. */
    static final double STAR_PROBABILITY = 0.015;
    /** Egy ütemben ekkora eséllyel jön új aszteroida az elején... */
    static final double ASTEROID_PROBABILITY = 0.03;
    /** ...és ütemenként ennyivel nő az esély (1 perc után kb. a duplája). */
    static final double ASTEROID_PROBABILITY_GROWTH = 0.00001;
    static final int MIN_SPEED = 2;
    static final int MAX_SPEED = 5;

    /** A név legnagyobb hossza (a nézetnek; ld. Leaderboard.MAX_NAME_LENGTH). */
    public static final int MAX_NAME_LENGTH = Leaderboard.MAX_NAME_LENGTH;

    private final Random random;
    /**
     * A ranglista: a backend belső része. Csomagszintű osztály, a nézet nem
     * éri el; a Game-en keresztül ment és olvas.
     */
    private final Leaderboard leaderboard;
    private final List<FallingObject> objects = new ArrayList<>();
    private final Set<Direction> pressed = EnumSet.noneOf(Direction.class);
    private Ship ship;
    private int lives;
    private int score;
    private long ticks;
    private boolean over;
    /** El van-e már mentve ennek a játéknak az eredménye (a newGame törli). */
    private boolean scoreSaved;

    /**
     * Új modell, és benne az első játék.
     *
     * @param repository a ranglista tárolója (a programban
     * JdbcHighScoreRepository, a tesztekben memóriabeli); a main adja
     */
    public Game(HighScoreRepository repository) {
        this(repository, new Random());
    }

    /**
     * Új modell a megadott véletlenszám-generátorral. Csomagszintű: csak a
     * tesztek használják (rögzített maggal), a nézet nem.
     *
     * @param repository a ranglista tárolója
     * @param random a véletlen forrása
     */
    Game(HighScoreRepository repository, Random random) {
        this.random = random;
        this.leaderboard = new Leaderboard(repository);
        newGame();
    }

    /**
     * Új játék ugyanabban a modellben: a hajó középre kerül, a tárgyak
     * eltűnnek, az életek, a pont és az idő az elejéről indul, és az új
     * eredmény újra menthető. A lenyomott irányokat is elfelejti, hogy az
     * előző játékból "beragadt" billentyű ne vigye a hajót.
     */
    public void newGame() {
        ship = new Ship((WIDTH - Ship.SIZE) / 2, HEIGHT - Ship.SIZE - 10);
        objects.clear();
        pressed.clear();
        lives = LIVES;
        score = 0;
        ticks = 0;
        over = false;
        scoreSaved = false;
    }

    /**
     * Egy irány billentyűjét lenyomták: a hajó ebbe az irányba megy, amíg
     * fel nem engedik.
     */
    public void press(Direction direction) {
        pressed.add(direction);
    }

    /**
     * Egy irány billentyűjét felengedték.
     */
    public void release(Direction direction) {
        pressed.remove(direction);
    }

    /**
     * Egy ütem: a hajó lép, a tárgyak esnek, ütközések, új tárgyak.
     * A játék vége után nem csinál semmit.
     */
    public void tick() {
        if (over) {
            return;
        }
        ticks++;
        for (Direction direction : pressed) {
            ship.move(direction, WIDTH, HEIGHT);
        }
        for (FallingObject object : objects) {
            object.fall();
        }
        handleCollisions();
        objects.removeIf(object -> object.getY() >= HEIGHT);
        spawnRandomObjects();
    }

    private void handleCollisions() {
        Iterator<FallingObject> iterator = objects.iterator();
        while (iterator.hasNext() && !over) {
            FallingObject object = iterator.next();
            if (!ship.intersects(object)) {
                continue;
            }
            iterator.remove();
            if (object.getKind() == FallingObject.Kind.STAR) {
                score++;
            } else {
                lives--;
                if (lives == 0) {
                    over = true;
                }
            }
        }
    }

    private void spawnRandomObjects() {
        if (random.nextDouble() < STAR_PROBABILITY) {
            spawn(randomObject(FallingObject.Kind.STAR));
        }
        double asteroidProbability = ASTEROID_PROBABILITY + ticks * ASTEROID_PROBABILITY_GROWTH;
        if (random.nextDouble() < asteroidProbability) {
            spawn(randomObject(FallingObject.Kind.ASTEROID));
        }
    }

    private FallingObject randomObject(FallingObject.Kind kind) {
        int size = FallingObject.sizeOf(kind);
        int x = random.nextInt(WIDTH - size + 1);
        int speed = MIN_SPEED + random.nextInt(MAX_SPEED - MIN_SPEED + 1);
        // A játéktér fölött indul, hogy "beússzon" a képbe.
        return new FallingObject(kind, x, -size, speed);
    }

    /**
     * A játék állapota a felületnek: változtathatatlan pillanatkép. A nézet
     * ebből rajzol, és minden rajzoláskor újat kér; a modell objektumait
     * nem kapja meg, ezért nem is módosíthatja őket (a lista is másolat).
     *
     * @return a mostani állapot
     */
    public GameStateDto getState() {
        List<GameStateDto.SpriteDto> objectDtos = new ArrayList<>();
        for (FallingObject object : objects) {
            GameStateDto.Kind kind = object.getKind() == FallingObject.Kind.STAR
                    ? GameStateDto.Kind.STAR : GameStateDto.Kind.ASTEROID;
            objectDtos.add(toDto(kind, object));
        }
        return new GameStateDto(toDto(GameStateDto.Kind.SHIP, ship), objectDtos, score, lives,
                getElapsedMillis(), over);
    }

    private static GameStateDto.SpriteDto toDto(GameStateDto.Kind kind, Sprite sprite) {
        return new GameStateDto.SpriteDto(kind, sprite.getX(), sprite.getY(),
                sprite.getWidth(), sprite.getHeight());
    }

    /**
     * Egy tárgy a játéktérre. Csomagszintű: a tesztek így tesznek konkrét
     * aszteroidát vagy csillagot a hajó fölé, véletlen nélkül.
     */
    void spawn(FallingObject object) {
        objects.add(object);
    }

    /**
     * @return a játék kezdete óta eltelt idő ezredmásodpercben (ütemekből
     * számolva, a vége után nem nő); csomagszintű, a nézet a
     * GameStateDto.elapsedMillis-t kapja
     */
    long getElapsedMillis() {
        return ticks * TICK_MS;
    }

    /**
     * A hajó entitás. Csomagszintű: a backend belső objektuma, a tesztek
     * használják; a nézet a getState()-ből kapja a hajó helyét.
     */
    Ship getShip() {
        return ship;
    }

    /**
     * @return a hulló tárgyak, csak olvasásra; csomagszintű (a teszteknek),
     * a nézet a getState()-et használja
     */
    List<FallingObject> getObjects() {
        return Collections.unmodifiableList(objects);
    }

    // A következő getterek is csomagszintűek (a teszteknek): a nézet a
    // getState() pillanatképéből olvassa ugyanezt.

    int getLives() {
        return lives;
    }

    int getScore() {
        return score;
    }

    boolean isOver() {
        return over;
    }

    // ----- A ranglista: a nézet csak ezeken keresztül éri el -----

    /**
     * Elmenti a befejezett játék eredményét a ranglistára. A nézet egy
     * kérést (SaveScoreRequest) küld, CSAK a névvel: a pontszámot a modell a saját állapotából veszi, a mentés
     * időpontját és a modellt (HighScore) a Leaderboard készíti.
     *
     * Egy játék eredménye egyszer menthető: a második hívás hiba, mert a
     * ranglistán nem szerepelhet kétszer ugyanaz a játék. A newGame után
     * az új játék eredménye ismét menthető.
     *
     * Az ellenőrzések sorrendje olyan, mint egy éles API-ban: ELŐBB a kérés
     * (a "payload") formai ellenőrzése (null kérés, rossz név:
     * IllegalArgumentException, mint HTTP-ben a 400 Bad Request), UTÁNA az
     * üzleti állapoté (nincs vége, már mentve: IllegalStateException, mint
     * a 409 Conflict). Így egy hibás kérés mindig ugyanazt a hibát kapja,
     * akármilyen állapotban van a játék. A scoreSaved csak a sikeres tárolás
     * UTÁN lesz igaz: ha a tárolás elszáll, az eredmény újra menthető.
     *
     * @param request a kérés; a név szóközök nélkül 1..MAX_NAME_LENGTH karakter
     * @throws IllegalArgumentException ha a kérés null, vagy a név nem
     * elfogadható (isValidName); ezt a játék állapotától függetlenül
     * @throws IllegalStateException ha a kérés jó, de a játéknak még nincs
     * vége, vagy az eredményét már elmentették
     * @throws StorageException ha a tárolás nem sikerült; ilyenkor az
     * eredmény nem számít mentettnek, a nézet újra próbálhatja
     */
    public void saveScore(SaveScoreRequest request) throws StorageException {
        if (request == null) {
            throw new IllegalArgumentException("The request must not be null");
        }
        if (!isValidName(request.name())) {
            throw new IllegalArgumentException("Invalid name: '" + request.name() + "'");
        }
        if (!over) {
            throw new IllegalStateException("The game is not over yet");
        }
        if (scoreSaved) {
            throw new IllegalStateException("The result of this game has already been saved");
        }
        leaderboard.save(request.name(), score);
        scoreSaved = true;
    }

    /**
     * A legjobb eredmények a felületnek: DTO-k, helyezéssel, a legjobbal az
     * elején, legfeljebb Leaderboard.TOP_LIMIT darab.
     *
     * Nincs limit paraméter: a lista hosszát a BACKEND szabja meg, mint egy
     * szerveren a lapméretet (page size). Ha a kliens kérhetné, akármekkora
     * listát lekérhetne (akár az egész táblát), és a szabály a felületekben
     * szétszóródna; így egy helyen van, és minden felület ugyanazt kapja.
     *
     * @return a lista; üres, ha még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    public List<HighScoreDto> topScores() throws StorageException {
        return leaderboard.top(Leaderboard.TOP_LIMIT);
    }

    /**
     * Elfogadható-e a név a ranglistára (a Leaderboard szabálya). A nézet
     * ezzel ellenőriz, mielőtt menteni próbálna, hogy a felhasználó
     * értelmes üzenetet kapjon, ne kivételt; így a nézetnek a
     * Leaderboardot nem kell ismernie.
     *
     * @param name a név
     * @return igaz, ha elfogadható
     */
    public static boolean isValidName(String name) {
        return Leaderboard.isValidName(name);
    }

}
