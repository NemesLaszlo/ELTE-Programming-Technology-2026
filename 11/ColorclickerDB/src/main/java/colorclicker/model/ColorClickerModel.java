package colorclicker.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.LongSupplier;

/**
 * A BACKEND egyetlen bejárata: a nézet (ColorClickerGUI, BoardGUI) ezt az
 * egy objektumot kapja, és csak ezt hívja. Benne van az aktuális játék (a
 * Board: tábla, kattintások, idő, szabályok) ÉS a ranglista (Leaderboard a
 * tárolóval) is.
 *
 * Miért egy osztály a kettő fölött? Korábban a nézet két backend-dolgot
 * tartott a kezében: maga hozta létre a táblát (new Board), és a játék
 * végén ő olvasta ki belőle a méretet és az időt, hogy átadja a
 * Leaderboardnak. Így a játék és a ranglista összekötése – mi kerül a
 * ranglistára, és mikor – a nézetben volt: egy másik nézet (pl. konzolos)
 * ezt újra megírná, és el is ronthatná (más időt ment, kétszer ment, félbe
 * hagyott játékot ment). Most ez a backend dolga:
 * - newGame(size): új tábla, a mérés (az óra) itt indul;
 * - saveScore(SaveScoreRequest): a nézet CSAK A NEVET adja, a méretet és
 *   az időt a backend a saját, befejezett játékából veszi; befejezetlen
 *   játékot és ugyanazt a játékot kétszer nem ment el;
 * - topScores(size): a ranglista DTO-kként, helyezéssel; hány sor, azt a
 *   backend dönti el (Leaderboard.TOP_LIMIT).
 * A nézet cserélhető, a játék és a ranglista együtt marad a backendben.
 *
 * A HATÁR, ahogy egy éles alkalmazásban (API):
 * - KIFELÉ csak DTO megy: a játék állapota GameStateDto (getState:
 *   módosíthatatlan, mély másolat), a ranglista HighScoreDto-k listája
 *   (topScores). Belső objektumot (Board, Field, HighScore, Leaderboard) a
 *   modell soha nem ad ki.
 * - BEFELÉ parancsok jönnek: egyszerű értékekkel (newGame(size),
 *   click(row, col)), vagy kérés-DTO-val (saveScore(SaveScoreRequest)).
 * - A Position (sor, oszlop) módosíthatatlan ÉRTÉKTÍPUS (rekord két
 *   int-tel): a nézet nem tud rajta keresztül semmit megváltoztatni, ezért
 *   a DTO-szerződés része lehet, és a click is ilyenekben adja vissza a
 *   változott mezőket. (Egy éles API-n ugyanígy: a pénznem, a dátum vagy egy
 *   koordináta módosíthatatlan értékként mehet a DTO-ban, nem kell neki
 *   külön "PositionDto".)
 *
 * A SZABÁLYT A FORDÍTÓ KÉNYSZERÍTI KI: a nézet a colorclicker.view, a
 * tároló a colorclicker.db csomagban van, a belső osztályok (Board, Field,
 * Leaderboard) és a ColorClickerModel nem-API tagjai csomagszintűek. A
 * nézet tehát csak azt éri el, ami itt public: ezt az osztályt (a
 * konstruktorokat, newGame, click, canClick, getState, getElapsedMillis,
 * saveScore, topScores, isValidName, MAX_NAME_LENGTH) és a határ típusait
 * (GameStateDto, FieldDto, HighScoreDto, SaveScoreRequest, Position,
 * StorageException). A HighScore és a HighScoreRepository azért public,
 * mert a db csomag (JdbcHighScoreRepository) valósítja meg a tárolót; a
 * nézet ezekre nem hivatkozik (ezt egy grep ellenőrzi, ld. a README-t).
 *
 * A modell nem tud a felületről (nincs benne Swing), és az adatbázisról
 * sem: csak a HighScoreRepository interfészt ismeri, amit a main ad át. Így
 * memóriabeli tárolóval, ablak és adatbázis nélkül tesztelhető (ld.
 * ColorClickerModelTest).
 */
public class ColorClickerModel {

    /** A név legnagyobb hossza (a Leaderboardé), a nézet üzenetéhez. */
    public static final int MAX_NAME_LENGTH = Leaderboard.MAX_NAME_LENGTH;

    /** A ranglista; a tárolót a konstruktor kapja. */
    private final Leaderboard leaderboard;
    /** A véletlen színek és mezők forrása; minden új táblát ez hajt. */
    private final Random random;
    /** Az óra (ezredmásodperc); a tesztek léptethető órát adnak. */
    private final LongSupplier clock;
    /** Az aktuális játék, vagy null, amíg nem volt newGame. */
    private Board board;
    /** Elmentettük-e már az aktuális játék eredményét; a newGame törli. */
    private boolean scoreSaved;

    /**
     * A program backendje: véletlen táblák, valódi óra.
     *
     * @param repository a ranglista tárolója (a programban
     * JdbcHighScoreRepository; a main köti össze)
     */
    public ColorClickerModel(HighScoreRepository repository) {
        this(repository, new Random(), System::currentTimeMillis);
    }

    /**
     * A tesztek konstruktora: rögzített magú Random-mal a játék menete,
     * léptethető órával az idő is kiszámítható.
     *
     * @param repository a ranglista tárolója
     * @param random a véletlen színek és mezők forrása
     * Csomagszintű: tesztelési beavatkozási pont (test seam), nem része a
     * nézetnek szánt API-nak. A program a fenti, egyparaméteres konstruktort
     * használja.
     *
     * @param clock az óra: a mostani idő ezredmásodpercben
     */
    ColorClickerModel(HighScoreRepository repository, Random random, LongSupplier clock) {
        this.leaderboard = new Leaderboard(repository);
        this.random = random;
        this.clock = clock;
    }

    // ----- A játék -----

    /**
     * Új játék: új, üres tábla, az óra innen méri az időt. Az előző játék
     * eldől, és az új eredménye újra menthető.
     *
     * @param boardSize a tábla mérete, legalább 1
     * @throws IllegalArgumentException ha a méret kisebb 1-nél
     */
    public void newGame(int boardSize) {
        board = new Board(boardSize, random, clock);
        scoreSaved = false;
    }

    /**
     * Igaz, ha a mezőre lehet kattintani: tart még a játék, és a mező üres
     * (ld. Board.canClick). Egyszerű kérdés, egyszerű válasz: a nézet ezzel
     * dönti el, hívja-e a click-et.
     *
     * @throws IllegalStateException ha még nem volt newGame
     * @throws IllegalArgumentException ha a hely a táblán kívül van
     */
    public boolean canClick(int row, int col) {
        return board().canClick(row, col);
    }

    /**
     * Kattintás egy mezőre: parancs (ld. Board.click).
     *
     * @return a változott mezők helye (módosíthatatlan lista). A Position
     * módosíthatatlan értéktípus, ezért kiadható; a nézetnek elég ezeket
     * frissítenie a következő getState pillanatképből
     * @throws IllegalStateException ha a mezőre nem lehet kattintani, vagy
     * még nem volt newGame
     * @throws IllegalArgumentException ha a hely a táblán kívül van
     */
    public List<Position> click(int row, int col) {
        return List.copyOf(board().click(row, col));
    }

    /**
     * Az aktuális játék pillanatképe a nézetnek: minden, amit kirajzol. Mély,
     * módosíthatatlan másolat: a backend következő lépése nem változtatja
     * meg, és a nézet sem tudja rajta keresztül a backendet módosítani.
     *
     * @return a pillanatkép
     * @throws IllegalStateException ha még nem volt newGame
     */
    public GameStateDto getState() {
        Board current = board();
        int size = current.getSize();
        List<List<FieldDto>> fields = new ArrayList<>();
        for (int row = 0; row < size; row++) {
            List<FieldDto> fieldRow = new ArrayList<>();
            for (int col = 0; col < size; col++) {
                fieldRow.add(toDto(current.get(row, col)));
            }
            fields.add(fieldRow);
        }
        return new GameStateDto(size, fields, current.getClickCount(),
                current.getElapsedMillis(), current.isOver());
    }

    /**
     * Az eltelt idő egymagában: SZÁNDÉKOSAN megtartott, szűk és olcsó
     * lekérdezés. Ugyanez a getState-ben is benne van; ez a nézet órájának
     * kell, ami 10 ezredmásodpercenként, másodpercenként százszor frissül:
     * ahhoz fölösleges lenne minden alkalommal az egész táblát lemásolni (a
     * 20 × 20-as táblán 400 FieldDto, százszor másodpercenként). Olyan, mint
     * egy éles API-n egy könnyű státusz-végpont (pl. GET /game/elapsed) a
     * teljes állapot (GET /game) mellett: aki csak egy számot akar, ne kelljen
     * az egészet lekérnie. Egy szám, nem belső objektum, ezért a határt nem
     * sérti.
     *
     * @return az aktuális játék ideje ezredmásodpercben; a játék vége után
     * már nem változik
     * @throws IllegalStateException ha még nem volt newGame
     */
    public long getElapsedMillis() {
        return board().getElapsedMillis();
    }

    /**
     * Belső mező -> DTO: a sorszám és a szín, másolatként.
     */
    private static FieldDto toDto(Field field) {
        return field.isEmpty() ? FieldDto.EMPTY : new FieldDto(field.getNumber(), field.getRgb());
    }

    private Board board() {
        if (board == null) {
            throw new IllegalStateException("No game has been started yet (call newGame)");
        }
        return board;
    }

    // ----- A ranglista -----

    /**
     * Elmenti az aktuális, BEFEJEZETT játék eredményét a ranglistára. A
     * nézet egy kérés-DTO-ban csak a nevet adja: a tábla méretét és az időt
     * a backend a saját játékából veszi, így a nézet nem menthet mást, mint
     * amit a játékos valóban elért.
     *
     * Az ellenőrzés SORRENDJE, ahogy egy éles API-n:
     * 1. ELŐSZÖR A KÉRÉS (a payload): null kérés vagy érvénytelen név ->
     *    IllegalArgumentException. Ez olyan, mint a HTTP 400 Bad Request: a
     *    kérés maga rossz, az állapottól függetlenül; a hívó javítsa ki.
     * 2. UTÁNA AZ ÁLLAPOT (az üzleti szabály): nincs játék, nincs még vége,
     *    vagy már elmentettük -> IllegalStateException. Ez olyan, mint a
     *    HTTP 409 Conflict: a kérés jó, de most nem teljesíthető.
     * Így ugyanarra a rossz kérésre mindig ugyanaz a válasz jön, bármi az
     * állapot, és a hívó a hibából tudja, mit kell javítania. Az állapot
     * (scoreSaved) csak sikeres tárolás után változik.
     *
     * @param request a kérés; benne a játékos neve, szóközök nélkül
     * 1..MAX_NAME_LENGTH karakter (a mentett név a levágott változat)
     * @throws IllegalArgumentException ha a kérés null, vagy a név
     * érvénytelen (ld. isValidName); ezt a backend az állapot előtt nézi
     * @throws IllegalStateException ha még nem volt játék, a játéknak még
     * nincs vége, vagy ennek a játéknak az eredményét már elmentettük (egy
     * játék egyszer kerülhet a ranglistára; a newGame után újra lehet)
     * @throws StorageException ha a tárolás nem sikerült; ekkor az eredmény
     * nem számít elmentettnek, a mentés megismételhető
     */
    public void saveScore(SaveScoreRequest request) throws StorageException {
        // 1. A kérés (400-as jellegű hiba).
        if (request == null) {
            throw new IllegalArgumentException("The save request must not be null");
        }
        if (!isValidName(request.name())) {
            throw new IllegalArgumentException("Invalid name: '" + request.name() + "'");
        }
        // 2. Az állapot (409-es jellegű hiba).
        if (!board().isOver()) {
            throw new IllegalStateException("The game is not over yet");
        }
        if (scoreSaved) {
            throw new IllegalStateException("The result of this game has already been saved");
        }
        leaderboard.save(request.name(), board.getSize(), board.getElapsedMillis());
        // Csak sikeres mentés után: ha a tároló hibát dobott, ide nem jutunk.
        scoreSaved = true;
    }

    /**
     * A legjobb idők egy táblaméretre: DTO-k, helyezéssel, a legjobbal az
     * elején (ld. Leaderboard.best). Hány sor jön vissza, azt a BACKEND
     * dönti el (Leaderboard.TOP_LIMIT, 10): nincs limit-paraméter, mert a
     * kliens nem kérhet tetszőleges méretű listát.
     *
     * @param boardSize a tábla mérete
     * @return a lista, legfeljebb 10 elemű; üres, ha erre a méretre még nincs
     * eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    public List<HighScoreDto> topScores(int boardSize) throws StorageException {
        return leaderboard.best(boardSize);
    }

    /**
     * Elfogadható-e a név (a Leaderboard szabálya). A nézet ezzel ellenőriz,
     * mielőtt menteni próbálna, hogy értelmes üzenetet mutathasson; az igazi
     * ellenőrzés a mentésnél, a backendben van.
     */
    public static boolean isValidName(String name) {
        return Leaderboard.isValidName(name);
    }

}
