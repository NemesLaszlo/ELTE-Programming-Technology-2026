package flood.model;

import java.time.LocalDateTime;

/**
 * Egy sor a toplistán, ahogy a NÉZET kapja: DTO (Data Transfer Object,
 * adatátviteli objektum). A backend (a Leaderboard) a modellből (Score)
 * állítja össze, a GameModel adja tovább a nézetnek, és pontosan azt
 * tartalmazza, amire a megjelenítéshez szükség van: a helyezést is, amit a
 * modell nem tárol (a tábla nem tudja, hányadik egy sor, az a lekérdezés
 * eredménye). A táblaméret nincs benne: a toplista eleve egy méretre szól.
 *
 * A nézet a DTO-t csak olvassa, nem küldi vissza: mentéskor csak a nevet
 * adja (GameModel.saveScore(new SaveScoreRequest(name))), az eredményt és
 * belőle a modellt a backend állítja elő.
 *
 * @param rank     a helyezés, 1-től
 * @param name     a játékos neve
 * @param steps    a lépések száma
 * @param seconds  a játék hossza másodpercben
 * @param playedAt mikor született az eredmény
 */
public record ScoreDto(int rank, String name, int steps, int seconds, LocalDateTime playedAt) {

}
