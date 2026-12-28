package it.polimi.ingsw.view.gui.effects;

import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Wave;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

/** The sounds are made by a script that cannot see how long the animations take: this can. */
class IncomingSoundTest {
    @ParameterizedTest
    @EnumSource(value = Sound.class, names = {"METEOR_LARGE", "METEOR_SMALL", "SHOT_COMING"})
    void itIsLoudestWhenItGetsThere(Sound sound) {
        assertEquals(Incoming.ARRIVAL, Wave.read(sound.paths().getFirst()).whenLoudest(), 0.15);
    }

    @Test
    void theLungeIsLoudestAsItLands() {
        Wave lunge = Wave.read(Sound.LUNGE.paths().getFirst());
        assertEquals(Incoming.RECOIL + Incoming.BLOW, lunge.whenLoudest(), 0.06);
        assertTrue(lunge.seconds() > Incoming.RECOIL + Incoming.BLOW, "there is a hole before what it hits is heard");
    }

    @Test
    void theEnginesRunForAsLongAsTheFireDoes() {
        Wave engines = Wave.read(Sound.ENGINES.paths().getFirst());
        double atFull = engines.peak(0.4, ShipPower.RELEASE);
        assertTrue(engines.peak(ShipPower.RELEASE + 0.6, engines.seconds()) < atFull / 2, "they are still going when the fire is out");
        assertTrue(engines.peak(ShipPower.RELEASE - 0.3, ShipPower.RELEASE) > atFull / 2, "they stop before the fire does");
    }
}
