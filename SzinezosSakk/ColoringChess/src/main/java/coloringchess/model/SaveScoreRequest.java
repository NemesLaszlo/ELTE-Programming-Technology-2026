package coloringchess.model;

/**
 * Mentési kérés a NÉZETTŐL a backend felé: DTO, ami a felületről érkezik
 * (GameModel.saveScore). Csak azt tartalmazza, amit a felhasználó ad meg: a
 * győztes nevét.
 *
 * Miért nincs benne, ki nyert? Mert azt a backend tudja, a saját (véget ért)
 * játékából. Ha a kérésből derülne ki, a felület – vagy egy webes
 * alkalmazásban bárki, aki kérést küld – akkor is pontot adhatna, ha senki
 * nem nyert. A backend a kérésben kapott adatot sem fogadja el vakon: a
 * nevet ellenőrzi (lásd GameModel.isValidName).
 *
 * @param name a győztes játékos neve
 */
public record SaveScoreRequest(String name) {
}
