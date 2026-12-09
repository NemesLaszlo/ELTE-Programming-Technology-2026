package dodger.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Tároló egy listában: a JDBC-s tároló helyett, a tesztekhez. Ez a
 * HighScoreRepository interfész haszna: a Leaderboard és a Game ranglistás
 * szabályai adatbázis nélkül, gyorsan tesztelhetők. A LeaderboardTest és a
 * GameTest is ezt használja, ezért külön osztály.
 *
 * Ugyanazt a sorrendet adja, mint a valódi lekérdezés: a nagyobb pontszám
 * elöl, egyenlőségnél a korábbi.
 */
class InMemoryHighScoreRepository implements HighScoreRepository {

    /** A tárolt eredmények; a tesztek közvetlenül megnézhetik. */
    final List<HighScore> scores = new ArrayList<>();

    @Override
    public void save(HighScore highScore) {
        scores.add(highScore);
    }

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
}
