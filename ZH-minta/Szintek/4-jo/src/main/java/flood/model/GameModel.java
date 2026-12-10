package flood.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A játék MODELLJE és egyben a BACKEND egyetlen belépési pontja: a nézet
 * ezt az egy objektumot kapja, és csak ezt hívja.
 *
 * A tábla mellett a játékmenetet is kezeli (lépésszám, győzelem), és ő
 * menti a megnyert játék eredményét, illetve ő adja a toplistát is. A
 * toplista szabályait a Leaderboard tudja, a tárolást a ScoreRepository
 * interfész mögötti perzisztencia réteg végzi – de mindkettő a backend
 * belső része: a nézet nem is látja őket.
 *
 * Miért így? Mert így a backend EGY EGYSÉG: ha a Swing felületet egyszer
 * lecseréljük (konzolra, webre, JavaFX-re), a játék szabályai és a toplista
 * mentése együtt, változatlanul jön át, az új felületnek csak a GameModel
 * metódusait kell hívnia. A konkrét tárolót (JDBC) a main adja át a
 * konstruktorban.
 *
 * Semmit nem tud a felületről, nem használ Swinget, és SQL-t sem
 * tartalmaz. Változás után értesíti a feliratkozókat (GameListener).
 */
public final class GameModel {

    /** Ennyi szín van a játékban; a nézet ennyi színt rendel hozzájuk. */
    public static final int COLOR_COUNT = Board.COLOR_COUNT;

    /** A név legfeljebb ennyi karakter lehet (a nézet ezt írja ki hibánál). */
    public static final int MAX_NAME_LENGTH = Leaderboard.MAX_NAME_LENGTH;

    /** A véletlenszám-generátor (a tábla sorsolásához). */
    private final Random random = new Random();
    /** A toplista szabályai; a tárolást a kapott ScoreRepository-ra bízza. */
    private final Leaderboard leaderboard;
    /** A feliratkozók, akiket minden változásról értesítünk. */
    private final List<GameListener> listeners = new ArrayList<>();

    /** Az aktuális tábla. */
    private Board board;
    /** Az aktuális tábla mérete (a mentéshez és az új játékhoz kell). */
    private BoardSize boardSize;
    /** A játékos eddigi lépései. */
    private int steps;
    /** true, ha a tábla egyszínű lett: a játékos nyert, már nem lehet lépni. */
    private boolean over;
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
     * egyszínű) táblával. A lépésszám nulláról indul.
     *
     * @param size a tábla mérete
     */
    public void newGame(BoardSize size) {
        boardSize = size;
        board = Board.random(size.getN(), random);
        steps = 0;
        over = false;
        scoreSaved = false;
        fireGameChanged();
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
        if (board.isUniform()) {
            over = true;
            for (GameListener listener : listeners) {
                listener.gameWon(steps);
            }
        }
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
        return new GameStateDto(boardSize, colors, steps, board.regionSize(), over);
    }

    /**
     * Elmenti a megnyert játék eredményét a kérésben kapott névvel. A nézet
     * csak a nevet küldi (SaveScoreRequest): a táblaméretet és a lépésszámot
     * a modell a saját állapotából veszi, így a felület nem menthet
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
     * @throws IllegalStateException    ha a játék még nem ért véget, vagy az
     *                                  eredményét már elmentettük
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
        if (!over) {
            throw new IllegalStateException("The game is not over yet");
        }
        if (scoreSaved) {
            throw new IllegalStateException("The score of this game has already been saved");
        }
        leaderboard.save(request.name(), boardSize, steps);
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

    private void fireGameChanged() {
        for (GameListener listener : listeners) {
            listener.gameChanged();
        }
    }
}
