package coloringchess.model;

/**
 * Egy mező helye a táblán. A (0, 0) a bal felső sarok, a sor lefelé, az
 * oszlop jobbra nő.
 *
 * Record: a fordító generálja az equals-t és a hashCode-ot, így két azonos
 * helyű Position egyenlő (pl. List.contains-szel kereshető).
 *
 * @param row a sor indexe (0..n-1)
 * @param col az oszlop indexe (0..n-1)
 */
public record Position(int row, int col) {

}
