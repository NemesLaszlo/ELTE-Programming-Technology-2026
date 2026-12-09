package colorclicker.model;

/**
 * A tábla egy mezőjének helye: sor és oszlop, 0-tól számozva. A modell része.
 *
 * A kiinduló változatban erre a java.awt.Point szolgált, ami az AWT osztálya:
 * a modell így a felület könyvtárától függött. Egy saját rekord két egész
 * számmal ugyanezt tudja, és a modell Swing/AWT nélkül marad.
 *
 * Rekord (record): csak adatot tároló osztály rövid írásmódja. A fordító
 * elkészíti a konstruktort, a row() és col() lekérdező metódusokat, valamint
 * az equals, hashCode és toString metódusokat. Az equals miatt két Position
 * akkor egyenlő, ha ugyanazt a mezőt jelöli, ezért használható listában
 * (contains, remove) és a tesztekben (assertEquals).
 *
 * Public, és átmehet a backend határán (a ColorClickerModel.click ilyenek
 * listáját adja vissza, a GameStateDto.field elfogadja): MÓDOSÍTHATATLAN
 * ÉRTÉKTÍPUS, nincs benne semmi, amin keresztül a nézet a backendet
 * megváltoztathatná. A módosíthatatlan értéktípusok a DTO-szerződés részei
 * lehetnek (mint egy éles API-n a dátum vagy a pénzösszeg); nem kell
 * hozzájuk külön "PositionDto". A belső, módosítható osztályok (Board,
 * Field) viszont csomagszintűek.
 *
 * @author pinter
 */
public record Position(int row, int col) {

}
