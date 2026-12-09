package diver.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Tároló egy memóriabeli listában: a JDBC-s tároló helyett, a tesztekhez.
 * Ez a HighScoreRepository interfész haszna: a backend (Game, Leaderboard)
 * szabályait gyorsan, fájl és szerver nélkül ellenőrizzük; az SQL-t a
 * JdbcHighScoreRepositoryTest teszteli külön.
 *
 * Külön osztály (nem egy teszt belső osztálya), mert a LeaderboardTest és a
 * GameTest is használja: a Game konstruktora is tárolót kér.
 */
class InMemoryHighScoreRepository implements HighScoreRepository {

    private final List<HighScore> scores = new ArrayList<>();

    @Override
    public void save(HighScore highScore) {
        scores.add(highScore);
    }

    /**
     * Ugyanaz a sorrend, mint a JDBC-s tárolóban: pontszám szerint
     * csökkenő, azonos pontszámnál a korábbi előrébb.
     */
    @Override
    public List<HighScore> findTop(int limit) {
        return scores.stream()
                .sorted(Comparator.comparingInt(HighScore::score).reversed()
                        .thenComparing(HighScore::createdAt))
                .limit(limit)
                .toList();
    }

    @Override
    public void deleteAll() {
        scores.clear();
    }

    /**
     * @return minden eltárolt eredmény, a mentés sorrendjében, csak
     * olvasásra (a tesztek ezzel nézik meg, mi került a tárolóba)
     */
    List<HighScore> scores() {
        return Collections.unmodifiableList(scores);
    }

}
