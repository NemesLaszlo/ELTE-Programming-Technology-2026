package colorclicker.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Memóriabeli tároló a tesztekhez: a HighScoreRepository egy lista fölött,
 * adatbázis nélkül (ld. a 10. heti LeaderboardTest). Ezért tesztelhető a
 * backend (Leaderboard, ColorClickerModel) SQLite-fájl és MySQL nélkül: a
 * backend csak az interfészt ismeri, nem tudja, mi van mögötte.
 *
 * A findBest ugyanúgy rendez, mint a JDBC-s tároló SQL-je: idő szerint
 * növekvően, egyenlő időnél a korábbi elöl.
 */
class InMemoryHighScoreRepository implements HighScoreRepository {

    /** Az eltárolt eredmények; a tesztek közvetlenül is megnézhetik. */
    final List<HighScore> scores = new ArrayList<>();

    @Override
    public void save(HighScore highScore) {
        scores.add(highScore);
    }

    @Override
    public List<HighScore> findBest(int size, int limit) {
        return scores.stream()
                .filter(s -> s.size() == size)
                .sorted(Comparator.comparingLong(HighScore::millis)
                        .thenComparing(HighScore::createdAt))
                .limit(limit)
                .toList();
    }

    @Override
    public void deleteAll() {
        scores.clear();
    }

}
