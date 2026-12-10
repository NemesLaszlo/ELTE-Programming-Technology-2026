/**
 * MODELL és BACKEND: a játék szabályai és állapota, és a toplista. A nézet
 * egyetlen backend-objektumot kap és hív, a játék modelljét: az menti el az
 * eredményt (pl. egy toplista-osztállyal, a perzisztencia rétegen át), és az
 * adja a toplistát is. A nézettel DTO-kon és parancsokon át beszél: befelé
 * parancsok és kérés-DTO (pl. SaveScoreRequest), kifelé DTO-k (pl.
 * ScoreDto; ajánlottan a játék állapota is, pl. GameStateDto). Swing / AWT
 * osztályt és SQL-t nem tartalmazhat.
 */
package game.model;
