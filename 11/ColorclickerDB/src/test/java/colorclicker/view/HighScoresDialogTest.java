package colorclicker.view;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * A nézet egyetlen ablak nélkül tesztelhető része: az idő formázása. A
 * formatTime csomagszintű, ezért a teszt a view csomagban van (korábban a
 * JDBC-teszt mellett volt, de a formázás a nézet dolga, nem a tárolóé).
 * Ablakot nem nyitunk, így a teszt grafikus felület nélkül is fut.
 */
public class HighScoresDialogTest {

    @Test
    public void timeIsFormattedAsMinutesSecondsMillis() {
        assertEquals("0:00.000", HighScoresDialog.formatTime(0));
        assertEquals("0:01.234", HighScoresDialog.formatTime(1234));
        assertEquals("1:02.345", HighScoresDialog.formatTime(62_345));
    }

}
