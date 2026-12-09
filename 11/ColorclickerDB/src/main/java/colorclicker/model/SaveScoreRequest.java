package colorclicker.model;

/**
 * A mentés kérése, ahogy a NÉZETTŐL a backendbe érkezik: bejövő DTO
 * (parancs). Csak azt tartalmazza, amit a felhasználó ad: a nevet.
 *
 * Miért nem elég egy String paraméter? Egy éles alkalmazásban a határon
 * átmenő adat mindkét irányban saját, a belső osztályoktól független típus:
 * kifelé a HighScoreDto és a GameStateDto, befelé ez. Így a backend
 * felülete (API) leírja, mit vár a felülettől, és ha később több adat kell
 * (pl. egy megjegyzés), a rekord bővül, a metódus aláírása nem változik.
 * Ami NINCS benne, az is fontos: a tábla mérete és az idő. Ezeket a backend
 * a saját, befejezett játékából veszi (ColorClickerModel.saveScore), így a
 * nézet nem küldhet be más eredményt, mint amit a játékos valóban elért.
 *
 * A nevet itt nem ellenőrizzük: a szabály egy helyen, a backendben
 * (Leaderboard) van, ott dől el, elfogadható-e.
 *
 * @param name a játékos neve, ahogy beírta (a backend vágja le és ellenőrzi)
 */
public record SaveScoreRequest(String name) {
}
