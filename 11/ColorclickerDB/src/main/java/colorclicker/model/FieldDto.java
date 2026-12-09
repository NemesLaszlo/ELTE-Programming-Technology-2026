package colorclicker.model;

/**
 * Egy mező, ahogy a NÉZET látja: kimenő DTO, a GameStateDto része.
 *
 * A backend mezője (Field) módosítható objektum (a Board színezi ki); ha a
 * nézet azt kapná meg, a kezében a backend belső állapota lenne. Ez a
 * rekord csak egy pillanatkép két számmal: megváltoztatni nem lehet, és a
 * backend későbbi lépései sem változtatják meg.
 *
 * A szín egész szám (0xRRGGBB), nem java.awt.Color: a backendben nincs AWT,
 * a Color-t a nézet készíti (new Color(rgb)).
 *
 * @param number hányadik kattintás színezte ki a mezőt (1-től), vagy 0, ha
 * üres
 * @param rgb a szín 0xRRGGBB alakban; üres mezőnél 0 (nincs jelentése)
 */
public record FieldDto(int number, int rgb) {

    /** Az üres mező pillanatképe. */
    public static final FieldDto EMPTY = new FieldDto(0, 0);

    /**
     * @return igaz, ha a mezőt még nem színezte ki kattintás
     */
    public boolean isEmpty() {
        return number == 0;
    }

}
