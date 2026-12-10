package flood.model;

/**
 * Mentési kérés a NÉZETTŐL a backend felé: DTO, ami a felületről érkezik
 * (GameModel.saveScore). Csak azt tartalmazza, amit a felhasználó ad meg: a
 * nevet.
 *
 * Miért nincs benne a lépésszám és az idő? Mert azt a backend tudja, a
 * saját (véget ért) játékából. Ha a kérés hozná, a felület – vagy egy
 * webes alkalmazásban bárki, aki kérést küld – tetszőleges eredményt
 * menthetne. A backend a kérésben kapott adatot sem fogadja el vakon: a
 * nevet ellenőrzi (lásd GameModel.isValidName).
 *
 * @param name a játékos neve
 */
public record SaveScoreRequest(String name) {
}
