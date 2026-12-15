package coloringchess.model;

/**
 * Egy játékos a toplistán: a MODELL. Ezzel dolgozik a backend (Leaderboard)
 * és a tároló (ScoreRepository): a tábla egy sora Java-objektumként. A tábla
 * oszlopai és a mezők egy az egyben megfelelnek egymásnak:
 *
 *   name TEXT      ->  String name
 *   wins INTEGER   ->  int wins
 *
 * A nézet NEM ezt kapja, hanem a belőle készített ScoreDto-t (ld.
 * Leaderboard.top): a modell a backend belső ügye, és szabadon változhat
 * anélkül, hogy a nézethez nyúlni kellene.
 *
 * Record: csak adatot hordoz, a konstruktort, a gettereket (name(),
 * wins()), az equals-t és a toString-et a fordító generálja.
 *
 * @param name a játékos neve
 * @param wins a megnyert játékok száma (a pontszáma)
 */
public record Score(String name, int wins) {

}
