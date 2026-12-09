package diver.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A Gyöngyhalász játék MODELLJE, a nézet egyetlen backend-objektuma: a
 * pályák, az aktuális pálya állapota, a búvár, a cápák, az életek, a
 * pontszám, az idő, minden szabály, ÉS a ranglista (mentés, lekérdezés).
 *
 * A modell nem tud a felületről (nincs Swing, AWT), sem az adatbázisról
 * (nincs SQL). Felület nélkül, JUnit-tal tesztelhető (GameTest),
 * tetszőleges pályákkal.
 *
 * A nyilvános felülete úgy néz ki, mint egy termék API-ja (backend ↔
 * frontend határ):
 * - BEFELÉ parancsok egyszerű értékekkel: move(Direction), tick(),
 *   newGame(), és kérés-objektum: saveScore(SaveScoreRequest);
 * - KIFELÉ csak DTO-k: getState() → GameStateDto (változhatatlan
 *   pillanatkép a pályáról, a búvárról, a cápákról, a számokról),
 *   topScores() → HighScoreDto-k. A lista hosszát a backend szabja meg
 *   (Leaderboard.TOP_LIMIT), nem a nézet.
 * A belső állapotot (a tiles tömb, a Shark-ok, a Level-ek) a nézet nem
 * kapja meg: a lekérdező getterek csomagszintűek, csak a tesztek
 * használják. Így a nézet nem tudja elrontani az állapotot, és a modell
 * belül szabadon átalakítható, amíg a DTO ugyanaz marad.
 *
 * MINIMÁLIS PUBLIKUS API: csak az publikus, amire a nézetnek (és a
 * main-nek) tényleg szüksége van: a Game(HighScoreRepository)
 * konstruktor, a parancsok (newGame, move, tick), a getState, a saveScore,
 * a topScores, az isValidName, a MAX_NAME_LENGTH és a változtathatatlan
 * beállítások (TICK_MS, SHARK_PERIOD, LIVES). Minden más csomagszintű
 * (a getterek, a pályás konstruktor, a Level, a Shark): ami nem publikus,
 * azt később szabadon átírhatjuk, mert biztosan senki nem épít rá
 * kívülről. A DTO-kban szereplő értéktípusok (Direction, Tile, és a
 * változtathatatlan Position rekord) viszont publikusak: egy
 * változtathatatlan értéktípus nyugodtan része lehet az API
 * szerződésének, ahogy maguk a DTO-k is.
 *
 * Miért itt a ranglista is? Mert a nézet így EGYETLEN objektumot kap és
 * hív: a Game-et. A ranglista backendjét (Leaderboard) a Game hozza létre
 * és tartja magánál; a nézet nem is látja (csomagszintű osztály). Ha a
 * felületet lecseréljük (pl. konzolra vagy webre), a játék szabályai és a
 * ranglista kezelése együtt maradnak a backendben, az új felületnek nem
 * kell újra megírnia, mikor és mit kell menteni. A pontszámot sem a nézet
 * adja át mentéskor (a SaveScoreRequest-ben csak a név van): a Game a SAJÁT,
 * befejezett játékának eredményét menti (saveScore), így a nézet nem tud
 * "csalni", és kétszer sem menthet.
 *
 * A tárolót (HighScoreRepository) a konstruktor kapja: a Game nem tudja,
 * adatbázis van-e mögötte (a programban JdbcHighScoreRepository, a
 * tesztekben InMemoryHighScoreRepository). Ezt a main köti össze.
 *
 * A Game egy példánya végigkíséri a program futását: új játéknál nem új
 * Game készül, hanem a newGame() visszaállítja a kezdőállapotot. Így a nézet
 * végig ugyanazt az objektumot tartja (a GamePanel is), és a ranglista sem
 * jön létre újra.
 *
 * A játék menete:
 * - a búvár a pálya kezdőhelyén (a hajónál) indul, 3 élettel; a cápák a
 *   kezdőhelyükön, az irányukba nézve;
 * - a búvár a WASD-dal egy mezőt lép (move): sziklára és a pályán kívülre
 *   nem; ha gyöngyre lép, felveszi: +1 pont;
 * - az idő ütemekben telik (tick): a nézet Timer-e TICK_MS-enként hívja;
 *   minden SHARK_PERIOD-ik ütemben a cápák egy mezőt lépnek, a falnál
 *   megfordulnak;
 * - ha a búvár egy cápa látóterébe kerül (a cápa mezője, vagy az előtte
 *   lévő VISION mező, sziklán át nem), elveszít egy életet, és visszakerül
 *   a kezdőhelyre; ezt minden búvárlépés és minden cápalépés után
 *   ellenőrizzük;
 * - ha a pálya minden gyöngyét felvette, jön a következő pálya (az utolsó
 *   után újra az első), a pontszám és az életek megmaradnak;
 * - 0 élettel vége a játéknak: a move és a tick nem csinál többé semmit;
 *   ekkor (egyszer) elmenthető az eredmény (saveScore).
 */
public class Game {

    /** Egy ütem hossza ezredmásodpercben (20 ütem / mp). */
    public static final int TICK_MS = 50;
    /** A cápák ennyi ütemenként lépnek egyet (fél másodperc). */
    public static final int SHARK_PERIOD = 10;
    /** Ennyi élettel indul a játék. */
    public static final int LIVES = 3;
    /**
     * A név legnagyobb hossza a ranglistán. A szabály a Leaderboardé; itt
     * csak továbbadjuk, hogy a nézetnek ne kelljen a Leaderboardot ismernie.
     */
    public static final int MAX_NAME_LENGTH = Leaderboard.MAX_NAME_LENGTH;

    /** A ranglista backendje: a Game hozza létre, a nézet nem látja. */
    private final Leaderboard leaderboard;

    private final List<Level> levels;
    private int levelIndex;
    private Level level;
    private Tile[][] tiles;
    private Position diver;
    private List<Shark> sharks;
    private int pearlsLeft;
    private int lives;
    private int score;
    private long ticks;
    private boolean over;
    /** Az aktuális játék eredménye el van-e már mentve (a newGame törli). */
    private boolean scoreSaved;

    /**
     * Új játék a 10 beépített pályával.
     *
     * @param repository a ranglista tárolója (a programban
     * JdbcHighScoreRepository; a main adja)
     */
    public Game(HighScoreRepository repository) {
        this(repository, Level.loadAll());
    }

    /**
     * Új játék a megadott pályákkal, sorban (a tesztek így adnak kis
     * pályákat). Csomagszintű, mint a Level: a nézet a beépített pályákkal
     * dolgozik, ezt csak a tesztek használják.
     *
     * @param repository a ranglista tárolója (a tesztekben memóriabeli)
     * @param levels a pályák; legalább egy
     */
    Game(HighScoreRepository repository, List<Level> levels) {
        if (levels.isEmpty()) {
            throw new IllegalArgumentException("At least one level is required");
        }
        this.leaderboard = new Leaderboard(repository);
        this.levels = List.copyOf(levels);
        newGame();
    }

    // ----- Parancsok a nézettől -----

    /**
     * Új játék ugyanezzel a Game-mel: az első pálya, teli életek, 0 pont,
     * 0 idő, és újra menthető eredmény. A nézet ezt hívja a "New game"
     * menüből és a játék vége után (nem hoz létre új Game-et).
     */
    public void newGame() {
        lives = LIVES;
        score = 0;
        ticks = 0;
        over = false;
        scoreSaved = false;
        startLevel(0);
    }

    /**
     * Az adott sorszámú pálya kiinduló állapota: a mezők másolata, a búvár a
     * kezdőhelyen, a cápák a kezdőhelyükön.
     */
    private void startLevel(int index) {
        levelIndex = index;
        level = levels.get(index);
        tiles = level.copyTiles();
        diver = level.getStart();
        sharks = level.newSharks();
        pearlsLeft = level.getPearlCount();
    }

    /**
     * A búvár egy lépése. Ha a célmező szikla vagy a pályán kívül van, nem
     * történik semmi. A játék vége után sem.
     *
     * @param direction az irány
     * @return igaz, ha a búvár lépett
     */
    public boolean move(Direction direction) {
        if (over) {
            return false;
        }
        Position next = diver.step(direction);
        if (!level.contains(next) || !getTile(next).isPassable()) {
            return false;
        }
        diver = next;
        if (getTile(diver) == Tile.PEARL) {
            tiles[diver.row()][diver.col()] = Tile.WATER;
            pearlsLeft--;
            score++;
        }
        if (pearlsLeft == 0) {
            startLevel((levelIndex + 1) % levels.size());
            return true;
        }
        checkSharks();
        return true;
    }

    /**
     * Egy ütem: az idő telik, és minden SHARK_PERIOD-ik ütemben a cápák
     * lépnek. A játék vége után nem csinál semmit.
     */
    public void tick() {
        if (over) {
            return;
        }
        ticks++;
        if (ticks % SHARK_PERIOD == 0) {
            for (Shark shark : sharks) {
                shark.patrol(level);
            }
            checkSharks();
        }
    }

    /**
     * Ha valamelyik cápa látja a búvárt: egy élet elvész, a búvár a
     * kezdőhelyre kerül; 0 élettel vége.
     */
    private void checkSharks() {
        for (Shark shark : sharks) {
            if (shark.sees(diver, level)) {
                lives--;
                diver = level.getStart();
                if (lives == 0) {
                    over = true;
                }
                return;
            }
        }
    }

    // ----- Az állapot a nézetnek: pillanatkép DTO -----

    /**
     * A játék mostani állapota a nézetnek: változhatatlan pillanatkép
     * (GameStateDto). A nézet minden rajzoláskor ezt kéri le, és csak
     * ebből dolgozik. A mezők és a cápák MÁSOLATOK: ha a nézet (vagy
     * bárki) a kapott objektummal ügyetlenkedik, a játék állapota nem
     * változik; és ha a játék továbblép, a már kiadott pillanatkép marad,
     * ami volt.
     *
     * A cápák látóterét is itt számoljuk ki (Shark.visibleCells), hogy a
     * nézetnek ne kelljen a szabályt ismernie és megismételnie.
     *
     * @return az állapot pillanatképe
     */
    public GameStateDto getState() {
        List<List<Tile>> rows = new ArrayList<>();
        for (Tile[] row : tiles) {
            rows.add(Arrays.asList(row.clone()));
        }
        List<GameStateDto.SharkDto> sharkDtos = new ArrayList<>();
        for (Shark shark : sharks) {
            sharkDtos.add(new GameStateDto.SharkDto(
                    shark.getPosition(), shark.getDirection(), shark.visibleCells(level)));
        }
        return new GameStateDto(rows, diver, sharkDtos, getLevelNumber(), getLevelCount(),
                pearlsLeft, lives, score, getElapsedMillis(), over);
    }

    // ----- Lekérdezések a teszteknek (csomagszintűek: a nézet a getState-et használja) -----

    /**
     * @param position egy mező a pályán
     * @return a mező fajtája (a felvett gyöngy helyén már víz)
     */
    Tile getTile(Position position) {
        return tiles[position.row()][position.col()];
    }

    int getRows() {
        return level.getRows();
    }

    int getCols() {
        return level.getCols();
    }

    Position getDiver() {
        return diver;
    }

    /**
     * @return a cápák (a belső entitások), csak olvasásra
     */
    List<Shark> getSharks() {
        return Collections.unmodifiableList(sharks);
    }

    /**
     * @return az aktuális pálya sorszáma, 1-től
     */
    int getLevelNumber() {
        return levelIndex + 1;
    }

    int getLevelCount() {
        return levels.size();
    }

    int getPearlsLeft() {
        return pearlsLeft;
    }

    int getLives() {
        return lives;
    }

    /**
     * @return az eddig felvett gyöngyök száma, minden pályán együtt
     */
    int getScore() {
        return score;
    }

    /**
     * @return a játék kezdete óta eltelt idő ezredmásodpercben (ütemekből
     * számolva, a vége után nem nő)
     */
    long getElapsedMillis() {
        return ticks * TICK_MS;
    }

    boolean isOver() {
        return over;
    }

    // ----- A ranglista: a nézet csak ezeken át éri el -----

    /**
     * Elmenti a befejezett játék eredményét a ranglistára, a kérésben
     * megadott névvel. A pontszámot NEM a hívó adja: a Game a saját
     * állapotából veszi (score), így a nézet csak a nevet kéri be, és nem
     * tud más pontszámot beküldeni. Egy játék eredménye egyszer menthető; a
     * newGame után az új játéké újra.
     *
     * A név ellenőrzése és a mentés időpontja a Leaderboard dolga; a Game
     * azt felügyeli, MIKOR szabad menteni.
     *
     * Az ellenőrzések sorrendje olyan, mint egy éles API-ban: ELŐBB a kérés
     * (a "payload") formai ellenőrzése (null kérés, rossz név:
     * IllegalArgumentException, mint HTTP-ben a 400 Bad Request), UTÁNA az
     * üzleti állapoté (nincs vége, már mentve: IllegalStateException, mint
     * a 409 Conflict). Így egy hibás kérés mindig ugyanazt a hibát kapja,
     * akármilyen állapotban van a játék. A scoreSaved csak a sikeres tárolás
     * UTÁN lesz igaz: ha a tárolás elszáll, az eredmény újra menthető.
     *
     * @param request a kérés: a játékos neve; szóközök nélkül
     * 1..MAX_NAME_LENGTH karakter (a szélein lévő szóközöket levágjuk)
     * @throws IllegalArgumentException ha a kérés null, vagy a név null,
     * üres vagy túl hosszú (isValidName); ezt a játék állapotától függetlenül
     * @throws IllegalStateException ha a kérés jó, de a játéknak még nincs
     * vége, vagy ennek a játéknak az eredménye már el van mentve
     * @throws StorageException ha a tárolás nem sikerült (ekkor az eredmény
     * nem számít mentettnek, újra próbálható)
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
            throw new IllegalStateException("The score of this game has already been saved");
        }
        leaderboard.save(request.name(), score);
        scoreSaved = true;
    }

    /**
     * A legjobb eredmények a nézetnek: DTO-k, helyezéssel, a legjobbal az
     * elején, legfeljebb Leaderboard.TOP_LIMIT darab (a Leaderboard
     * állítja össze).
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
     * Elfogadható-e a név a ranglistára: szóközök nélkül 1..MAX_NAME_LENGTH
     * karakter. A nézet ezzel ellenőriz, mielőtt menteni próbálna, hogy a
     * felhasználó értelmes üzenetet kapjon, ne kivételt. A szabály a
     * Leaderboardé; a Game csak továbbadja, hogy a nézet csak a Game-et
     * ismerje.
     *
     * @param name a név
     * @return igaz, ha elfogadható
     */
    public static boolean isValidName(String name) {
        return Leaderboard.isValidName(name);
    }

}
