package coloringchess.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A játék MODELLJE és egyben a BACKEND egyetlen belépési pontja: a nézet
 * ezt az egy objektumot kapja, és csak ezt hívja.
 *
 * A tábla mellett a játékmenetet is kezeli (ki következik, hátralévő idő, a
 * játék vége, győztes), és ő növeli a győztes pontszámát, illetve ő adja a
 * toplistát is. A toplista szabályait a Leaderboard tudja, a tárolást a
 * ScoreRepository interfész mögötti perzisztencia réteg végzi – de mindkettő
 * a backend belső része: a nézet nem is látja őket.
 *
 * Miért így? Mert így a backend EGY EGYSÉG: ha a Swing felületet egyszer
 * lecseréljük (konzolra, webre, JavaFX-re), a játék szabályai és a toplista
 * együtt, változatlanul jönnek át, az új felületnek csak a GameModel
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

    /** Egy játék ennyi másodpercig tart. */
    public static final int GAME_SECONDS = 60;

    /** A név legfeljebb ennyi karakter lehet (a nézet ezt írja ki hibánál). */
    public static final int MAX_NAME_LENGTH = Leaderboard.MAX_NAME_LENGTH;

    /** A véletlenszám-generátor (a blokkolt mezők sorsolásához). */
    private final Random random = new Random();
    /** A toplista szabályai; a tárolást a kapott ScoreRepository-ra bízza. */
    private final Leaderboard leaderboard;
    /** A feliratkozók, akiket minden változásról értesítünk. */
    private final List<GameListener> listeners = new ArrayList<>();

    /** Az aktuális tábla. */
    private Board board;
    /** Az aktuális tábla mérete (az új játékhoz és a nézetnek kell). */
    private BoardSize boardSize;
    /** A soron következő játékos. */
    private Player current;
    /** true, ha a legutóbbi lépés után a másik játékos kimaradt (nem tudott lépni). */
    private boolean skipped;
    /** A hátralévő játékidő másodpercben. */
    private int remainingSeconds;
    /** true, ha a játék véget ért (győzelem, döntetlen, lejárt idő): ekkor már nem lehet lépni. */
    private boolean over;
    /** A győztes, ha a játék győzelemmel ért véget; különben null. */
    private Player winner;
    /** true, ha ennek a játéknak a győzelmét már elmentettük. */
    private boolean scoreSaved;

    /**
     * Valódi véletlenszámokkal dolgozó modell, rögtön egy 8×8-as játékkal.
     *
     * @param repository a pontszámok tárolója (a programban
     *                   persistence.JdbcScoreRepository, a main adja át)
     */
    public GameModel(ScoreRepository repository) {
        this.leaderboard = new Leaderboard(repository);
        newGame(BoardSize.LARGE);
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
     * Új játékot kezd a megadott méretű táblával: n × n-es táblán n
     * véletlenszerűen elhelyezett blokkolt mezővel. A világos kezd, az idő
     * GAME_SECONDS-ról indul.
     *
     * @param size a tábla mérete
     */
    public void newGame(BoardSize size) {
        boardSize = size;
        board = Board.create(size.getN(), size.getN(), random);
        current = Player.WHITE;
        skipped = false;
        remainingSeconds = GAME_SECONDS;
        over = false;
        winner = null;
        scoreSaved = false;
        fireGameChanged();
    }

    /**
     * A soron következő játékos a bástyájával a (row, col) mezőre lép. Ha a
     * lépés nem szabályos (nem egy sorban vagy oszlopban van, blokkolt mező
     * vagy a másik bástya van az úton), vagy a játék már véget ért, nem
     * történik semmi.
     *
     * Szabályos lépés után a megtett út a játékos színét kapja. Ha minden
     * mező színt kapott, vége a játéknak; különben a másik játékos
     * következik – kivéve, ha az nem tud lépni (blokkolt mezők és a másik
     * bástya zárják körbe): akkor kimarad, és újra ugyanaz a játékos lép.
     *
     * @param row a célmező sora
     * @param col a célmező oszlopa
     */
    public void select(int row, int col) {
        if (over || !board.legalMoves(current).contains(new Position(row, col))) {
            return;
        }
        board.move(current, row, col);
        Player next = current.other();
        if (!board.isFull() && board.hasMoves(next)) {
            // A szokásos eset: a másik játékos következik.
            current = next;
            skipped = false;
            fireGameChanged();
        } else if (!board.isFull() && board.hasMoves(current)) {
            // A másik bástyát körbezárták: kimarad, újra a mostani lép.
            skipped = true;
            fireGameChanged();
        } else {
            // Megtelt a tábla. (Ha egyik bástya sem tudna lépni, az is a
            // játék vége lenne; összefüggő szabad mezők mellett ez nem
            // fordulhat elő, lásd Board.create.)
            finish();
        }
    }

    /**
     * Eltelt egy másodperc. A nézet időzítője hívja másodpercenként. Ha
     * lejárt az idő, a játék győztes nélkül véget ér.
     */
    public void tick() {
        if (over) {
            return;
        }
        remainingSeconds--;
        if (remainingSeconds > 0) {
            fireGameChanged();
            return;
        }
        over = true;
        fireGameChanged();
        for (GameListener listener : listeners) {
            listener.timeUp();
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
        List<List<CellState>> cells = new ArrayList<>();
        for (int row = 0; row < n; row++) {
            List<CellState> line = new ArrayList<>();
            for (int col = 0; col < n; col++) {
                line.add(board.cellAt(row, col));
            }
            cells.add(line);
        }
        List<Position> moves = over ? List.of() : board.legalMoves(current);
        return new GameStateDto(boardSize, cells,
                board.rookOf(Player.WHITE), board.rookOf(Player.BLACK), current, skipped, moves,
                board.count(CellState.WHITE), board.count(CellState.BLACK),
                remainingSeconds, over);
    }

    /**
     * Eggyel megnöveli a győztes pontszámát a kérésben kapott névvel. A
     * nézet csak a nevet küldi (SaveScoreRequest): hogy volt-e győztes, azt
     * a modell a saját állapotából tudja, így a felület nem adhat pontot egy
     * döntetlen, félbehagyott vagy időtúllépéssel véget ért játékért.
     *
     * Egy játék győzelme csak egyszer menthető; új játék után (newGame)
     * újra lehet menteni. Ha a tárolás nem sikerül, a játék nem számít
     * mentettnek, a mentés újra megpróbálható.
     *
     * Az ellenőrzés sorrendje, mint egy jól megírt szerveres API-nál: előbb a
     * kérés tartalma (hiányzó kérés, érvénytelen név: IllegalArgumentException),
     * csak utána a játék állapota (nincs győztes, vagy már mentettük:
     * IllegalStateException).
     *
     * @param request a mentési kérés (a győztes neve, lásd isValidName)
     * @throws IllegalStateException    ha a játéknak (még) nincs győztese,
     *                                  vagy a győzelmet már elmentettük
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
        if (winner == null) {
            throw new IllegalStateException("Only a won game can be saved");
        }
        if (scoreSaved) {
            throw new IllegalStateException("The win of this game has already been saved");
        }
        leaderboard.addWin(request.name());
        scoreSaved = true;
    }

    /**
     * A toplista a nézetnek: DTO-k, helyezéssel, a legtöbbet nyert
     * játékossal az elején (legfeljebb Leaderboard.TOP_LIMIT sor).
     *
     * @return a lista; üres, ha még nincs eredmény
     * @throws StorageException ha az olvasás nem sikerült
     */
    public List<ScoreDto> topScores() throws StorageException {
        return leaderboard.top();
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
     * A játék vége: a több mezőt színező játékos nyer, egyenlőségnél
     * döntetlen.
     */
    private void finish() {
        over = true;
        int white = board.count(CellState.WHITE);
        int black = board.count(CellState.BLACK);
        if (white != black) {
            winner = white > black ? Player.WHITE : Player.BLACK;
        }
        fireGameChanged();
        for (GameListener listener : listeners) {
            if (winner != null) {
                listener.gameWon(winner, white, black);
            } else {
                listener.gameDrawn(white, black);
            }
        }
    }

    private void fireGameChanged() {
        for (GameListener listener : listeners) {
            listener.gameChanged();
        }
    }
}
