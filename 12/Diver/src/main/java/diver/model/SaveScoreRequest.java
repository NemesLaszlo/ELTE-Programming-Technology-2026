package diver.model;

/**
 * A nézet KÉRÉSE a backend felé: "mentsd el a befejezett játék eredményét
 * ezzel a névvel" (Game.saveScore). Egy termékben is így néz ki egy API
 * határa: befelé parancsok és kérés-objektumok (request DTO) jönnek,
 * kifelé válasz-DTO-k mennek (GameStateDto, HighScoreDto); a nézet soha
 * nem kap és nem ad át belső objektumot (HighScore, Shark, Level).
 *
 * Miért nincs benne a pontszám? Mert azt a backend tudja, nem a felület: a
 * Game a SAJÁT, befejezett játékának eredményét menti. Ha a kérés
 * tartalmazná, a felület (vagy egy hibás, rosszindulatú kliens) bármilyen
 * pontszámot beküldhetne. A kérésben csak az van, amit a felhasználó
 * ténylegesen megad: a név.
 *
 * Miért rekord, és miért nem csak egy String? Mert a kérés így bővíthető
 * (pl. később egy "megjegyzés" mező) anélkül, hogy a Game.saveScore
 * aláírása változna, és a neve megmondja, mire való. A név ellenőrzése nem
 * itt van, hanem a backendben (Leaderboard.isValidName): a kérés csak
 * adatot visz, a szabályok a backend dolga.
 *
 * @param name a játékos neve, ahogy a felhasználó beírta
 */
public record SaveScoreRequest(String name) {

}
