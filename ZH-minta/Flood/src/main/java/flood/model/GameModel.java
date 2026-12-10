package flood.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A játék MODELLJE és egyben a BACKEND egyetlen belépési pontja: a nézet
 * ezt az egy objektumot kapja, és csak ezt hívja.
 *
 * A tábla mellett a játékmenetet is kezeli (lépésszám, lépéskorlát, eltelt
 * idő, győzelem, vereség, festékcsepp), és ő menti a megnyert játék
 * eredményét, illetve ő adja a toplistát is. A toplista szabályait a
 * Leaderboard tudja, a tárolást a ScoreRepository interfész mögötti
 * perzisztencia réteg végzi – de mindkettő a backend belső része: a nézet
 * nem is látja őket.
 *
 * Miért így? Mert így a backend EGY EGYSÉG: ha a Swing felületet egyszer
 * lecseréljük (konzolra, webre, JavaFX-re), a játék szabályai és a toplista
 * mentése együtt, változatlanul jön át, az új felületnek csak a GameModel
 * metódusait kell hívnia. A konkrét tárolót (JDBC) a main adja át a
 * konstruktorban.
 *
 * Semmit nem tud a felületről, nem használ Swinget, és SQL-t sem
 * tartalmaz. Az időt sem maga méri: a nézetben lévő javax.swing.Timer
 * másodpercenként meghívja a tick() metódust. Így a modell az időzítőtől
 * is független: egy másik felület másképp is léptetheti.
 *
 * Változás után értesíti a feliratkozókat (GameListener).
 */
public final class GameModel {

    /** Ennyi szín van a játékban; a nézet ennyi színt rendel hozzájuk. */
    public static final int COLOR_COUNT = Board.COLOR_COUNT;

    /** Ennyi másodpercenként hullik egy festékcsepp. */
    public static final int DROP_PERIOD = 15;

    /** A név legfeljebb ennyi karakter lehet (a nézet ezt írja ki hibánál). */
    public static final int MAX_NAME_LENGTH = Leaderboard.MAX_NAME_LENGTH;

    /** A véletlenszám-generátor (a tábla és a festékcsepp sorsolásához). */
    private final Random random = new Random();
    /** A toplista szabályai; a tárolást a kapott ScoreRepository-ra bízza. */
    private final Leaderboard leaderboard;
    /** A feliratkozók, akiket minden változásról értesítünk. */
    private final List<GameListener> listeners = new ArrayList<>();

    /** Az aktuális tábla. */
    private Board board;
    /** Az aktuális tábla mérete (a lépéskorláthoz, a mentéshez és az új játékhoz kell). */
    private BoardSize boardSize;
    /** A játékos eddigi lépései (a festékcsepp nem számít bele). */
    private int steps;
    /** A játék kezdete óta eltelt másodpercek. */
    private int elapsedSeconds;
    /** true, ha a játék véget ért (győzelem vagy vereség): ekkor már nem lehet lépni. */
    private boolean over;
    /** true, ha a játékos nyert (csak a megnyert játék menthető). */
    private boolean won;
    /** true, ha ennek a játéknak az eredményét már elmentettük. */
    private boolean scoreSaved;

    /**
     * Valódi véletlenszámokkal dolgozó modell, rögtön egy 10×10-es játékkal.
     *
     * @param repository az eredmények tárolója (a programban
     *                   persistence.JdbcScoreRepository, a main adja át)
     */
    public GameModel(ScoreRepository repository) {
        this.leaderboard = new Leaderboard(repository);
        newGame(BoardSize.MEDIUM);
    }

    /**
     * Feliratkozás a modell eseményeire.
     *
     * @param listener a feliratkozó (nálunk a GameWindow)
     */
    public void addListener(GameListener listener) {
        listeners.add(listener);
    }

    /**
     * Új játékot kezd a megadott méretű, véletlen színezésű (de nem
     * egyszínű) táblával. A lépésszám és az idő nulláról indul.
     *
     * @param size a tábla mérete
     */
    public void newGame(BoardSize size) {
        start(size, Board.random(size.getN(), random));
    }

    /**
     * A játékos a (row, col) mezőre kattint: az elárasztott terület a mező
     * színét kapja. Ha a mező színe megegyezik a terület színével, nem
     * történik semmi, és ez nem számít lépésnek. Ha a játék már véget ért,
     * szintén nem történik semmi.
     *
     * @param row a sor indexe
     * @param col az oszlop indexe
     */
    public void select(int row, int col) {
        if (over) {
            return;
        }
        if (!board.flood(board.colorAt(row, col))) {
            return;
        }
        steps++;
        fireGameChanged();
        checkEnd();
    }

    /**
     * Eltelt egy másodperc. A nézet időzítője hívja másodpercenként.
     *
     * Minden DROP_PERIOD-adik másodpercben festékcsepp hullik: a gép egy
     * véletlen, még el nem árasztott mezőt átfest egy másik, véletlen
     * színre. A lépésszámba nem számít bele.
     */
    public void tick() {
        if (over) {
            return;
        }
        elapsedSeconds++;
        if (elapsedSeconds % DROP_PERIOD == 0) {
            dropPaint();
        }
        fireGameChanged();
        // Ritkán, de előfordulhat, hogy épp a festékcsepp festi át az utolsó
        // eltérő mezőt a terület színére – ezt is győzelemnek számítjuk.
        checkEnd();
    }

    /**
     * A játék állapota pillanatképként, a nézetnek (lásd GameStateDto). A
     * nézet ebből rajzol; a táblát és a modell belső objektumait nem kapja
     * meg.
     *
     * @return az aktuális állapot megváltoztathatatlan másolata
     */
    public GameStateDto getState() {
        int n = board.getSize();
        List<List<Integer>> colors = new ArrayList<>();
        for (int row = 0; row < n; row++) {
            List<Integer> line = new ArrayList<>();
            for (int col = 0; col < n; col++) {
                line.add(board.colorAt(row, col));
            }
            colors.add(line);
        }
        return new GameStateDto(boardSize, colors, steps, elapsedSeconds, board.regionSize(), over);
    }

    /**
     * Elmenti a megnyert játék eredményét a kérésben kapott névvel. A nézet
     * csak a nevet küldi (SaveScoreRequest): a táblaméretet, a lépésszámot és
     * az időt a modell a saját állapotából veszi, így a felület nem menthet
     * "kitalált" eredményt.
     *
     * Egy játék eredménye csak egyszer menthető; új játék után (newGame)
     * újra lehet menteni. Ha a tárolás nem sikerül, a játék nem számít
     * mentettnek, a mentés újra megpróbálható.
     *
     * Az ellenőrzés sorrendje, mint egy jól megírt szerveres API-nál: előbb a
     * kérés tartalma (hiányzó kérés, érvénytelen név: IllegalArgumentException),
     * csak utána a játék állapota (még nem nyert, vagy már mentettük:
     * IllegalStateException).
     *
     * @param request a mentési kérés (a játékos neve, lásd isValidName)
     * @throws IllegalStateException    ha a játékot (még) nem nyerte meg a
     *                                  játékos, vagy az eredményét már elmentettük
     * @throws IllegalArgumentException ha a kérés hiányzik, vagy a név érvénytelen
     * @throws StorageException         ha a tárolás nem sikerült
     */
    public void saveScore(SaveScoreRequest request) throws StorageException {
        // Előbb a kérés (mint egy szervernél a 400-as hiba: hibás a kérés),
        // csak utána az állapot (409: a kérés jó, de most nem teljesíthető).
        if (request == null || !isValidName(request.name())) {
            throw new IllegalArgumentException("Invalid save request: "
                    + (request == null ? null : request.name()));
        }
        if (!won) {
            throw new IllegalStateException("Only a won game can be saved");
        }
        if (scoreSaved) {
            throw new IllegalStateException("The score of this game has already been saved");
        }
        leaderboard.save(request.name(), boardSize, steps, elapsedSeconds);
        scoreSaved = true;
    }

    /**
     * Az adott méretű tábla toplistája a nézetnek: DTO-k, helyezéssel, a
     * legjobbal az elején (legfeljebb Leaderboard.TOP_LIMIT sor).
     *
     * @param size a tábla mérete
     * @return a lista; üres, ha még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    public List<ScoreDto> topScores(BoardSize size) throws StorageException {
        return leaderboard.top(size);
    }

    /**
     * Elfogadható-e a név a toplistára. A nézet ezzel ellenőriz, mielőtt
     * menteni próbálna, hogy a felhasználó értelmes üzenetet kapjon, ne
     * kivételt. A szabályt a Leaderboard tudja; a nézet így azt sem ismeri.
     *
     * @param name a vizsgált név
     * @return true, ha a név megfelel a szabálynak
     */
    public static boolean isValidName(String name) {
        return Leaderboard.isValidName(name);
    }

    /**
     * Az új játék közös része: a tábla és a számlálók alaphelyzetbe.
     */
    private void start(BoardSize size, Board fresh) {
        boardSize = size;
        board = fresh;
        steps = 0;
        elapsedSeconds = 0;
        over = false;
        won = false;
        scoreSaved = false;
        fireGameChanged();
    }

    /**
     * Festékcsepp: egy véletlen, a területen KÍVÜLI mező új, véletlen színt
     * kap (a régitől különbözőt). A területen belüli mezőt nem festjük át,
     * mert az a játékos munkáját rombolná le.
     *
     * A k-adik kívüli mezőt keressük meg, ahol k véletlen: így minden kívüli
     * mező egyforma eséllyel kerül sorra.
     */
    private void dropPaint() {
        int n = board.getSize();
        boolean[][] region = board.region();
        int outside = n * n - board.regionSize();
        if (outside == 0) {
            return;     // egyszínű tábla: ilyenkor a játék már véget ért
        }
        int k = random.nextInt(outside);
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                if (region[row][col]) {
                    continue;
                }
                if (k > 0) {
                    k--;
                    continue;
                }
                // A régi színt kihagyva sorsolunk: 0..COLOR_COUNT-2, és a
                // régi színtől kezdve eggyel feljebb toljuk.
                int old = board.colorAt(row, col);
                int color = random.nextInt(COLOR_COUNT - 1);
                if (color >= old) {
                    color++;
                }
                board.paint(row, col, color);
                for (GameListener listener : listeners) {
                    listener.paintDropped(row, col);
                }
                return;
            }
        }
    }

    /**
     * A játék vége: ha a tábla egyszínű, győzelem; különben ha elfogytak a
     * lépések, vereség. A győzelmet vizsgáljuk előbb, így az utolsó
     * megengedett lépéssel még lehet nyerni.
     */
    private void checkEnd() {
        if (over) {
            return;
        }
        if (board.isUniform()) {
            over = true;
            won = true;
            for (GameListener listener : listeners) {
                listener.gameWon(steps, elapsedSeconds);
            }
        } else if (steps >= boardSize.getMoveLimit()) {
            over = true;
            for (GameListener listener : listeners) {
                listener.gameLost(steps, elapsedSeconds);
            }
        }
    }

    private void fireGameChanged() {
        for (GameListener listener : listeners) {
            listener.gameChanged();
        }
    }
}
