package io.github.yanney.cobblemonskyblock;

import io.github.yanney.cobblemonskyblock.space.Meteorite;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le repère de la météorite : faisceau allumé, jusqu'à l'arrivée ou la sortie de Deoxys. */
class MeteoriteMarkerTest {
    @Test
    void shownOnlyWhileTheBeamLeadsSomewhere() {
        assertFalse(Meteorite.showsMarker(false, false, 110, 9), "faisceau éteint");
        assertTrue(Meteorite.showsMarker(true, false, 110, 9), "faisceau allumé, au loin");
        assertFalse(Meteorite.showsMarker(true, true, 110, 9), "Deoxys déjà sorti");
    }

    @Test
    void hiddenOnceArrived() {
        assertTrue(Meteorite.showsMarker(true, false, 13, 9));
        assertFalse(Meteorite.showsMarker(true, false, 12.9, 9));
    }
}
