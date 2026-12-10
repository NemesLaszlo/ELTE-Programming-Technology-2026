package flood.model;

import java.time.LocalDateTime;

/**
 * Egy eredmény a toplistán: a MODELL. Ezzel dolgozik a backend
 * (Leaderboard) és a tároló (ScoreRepository): a tábla egy sora
 * Java-objektumként. A tábla oszlopai és a mezők egy az egyben
 * megfelelnek egymásnak:
 *
 *   name TEXT            ->  String name
 *   board_size INTEGER   ->  int boardSize
 *   steps INTEGER        ->  int steps
 *   seconds INTEGER      ->  int seconds
 *   played_at TIMESTAMP  ->  LocalDateTime playedAt
 *
 * A nézet NEM ezt kapja, hanem a belőle készített ScoreDto-t (ld.
 * Leaderboard.top): a modell a backend belső ügye, és szabadon változhat
 * anélkül, hogy a nézethez nyúlni kellene.
 *
 * Record: csak adatot hordoz, a konstruktort, a gettereket (name(),
 * steps() …), az equals-t és a toString-et a fordító generálja. Az adatokat
 * a backend ellenőrzi, mielőtt Score-t készít (Leaderboard.save).
 *
 * @param name      a játékos neve
 * @param boardSize a tábla oldalhossza (6, 10 vagy 14)
 * @param steps     a lépések száma
 * @param seconds   a játék hossza másodpercben
 * @param playedAt  mikor született az eredmény
 */
public record Score(String name, int boardSize, int steps, int seconds, LocalDateTime playedAt) {

}
