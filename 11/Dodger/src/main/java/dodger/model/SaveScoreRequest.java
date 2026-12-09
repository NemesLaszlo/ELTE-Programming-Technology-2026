package dodger.model;

/**
 * A mentés KÉRÉSE, ahogy a felületről a backendbe érkezik: egy parancs
 * (command) a nézettől, adatátviteli rekordként. Csak azt tartalmazza, amit
 * a felhasználó ad meg: a nevet.
 *
 * Miért nincs benne a pontszám? Mert azt nem a felület tudja, hanem a
 * backend: a Game a saját, befejezett játékából veszi. Ha a kérésben
 * pontszám is lenne, bármelyik felület (vagy egy hálózaton érkező kérés)
 * tetszőleges eredményt menthetne. Egy éles rendszerben ugyanígy van: a
 * kliens kérést küld (pl. egy REST-hívás JSON-törzse), a szerver
 * ellenőrzi és a saját adataival egészíti ki.
 *
 * Miért rekord, és nem csak egy String paraméter? Mert a kérés így
 * bővíthető (pl. később egy nehézségi szint) anélkül, hogy a saveScore
 * szignatúrája változna, és a határon átmenő adat egy helyen, névvel
 * le van írva. A név ellenőrzése nem itt, hanem a backendben történik
 * (Game.saveScore -> Leaderboard), mert a kérést bárki összerakhatja.
 *
 * @param name a játékos neve, ahogy beírta (a backend vágja le és
 * ellenőrzi)
 */
public record SaveScoreRequest(String name) {
}
