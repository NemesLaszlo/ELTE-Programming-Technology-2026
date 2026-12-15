package coloringchess.model;

/**
 * A tárolás hibája: az adatbázis nem érhető el, nem sikerült írni vagy
 * olvasni. A tároló (persistence.JdbcScoreRepository) ebbe csomagolja a
 * SQLException-t, így a backend és a nézet nem függ a java.sql csomagtól.
 *
 * Ellenőrzött kivétel: a hívónak döntenie kell, mit tesz vele (a játék
 * hibaüzenetet mutat, és megy tovább).
 */
public class StorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * @param message mi nem sikerült
     * @param cause   az eredeti kivétel (pl. SQLException)
     */
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }

}
