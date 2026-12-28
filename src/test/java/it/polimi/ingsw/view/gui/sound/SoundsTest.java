package it.polimi.ingsw.view.gui.sound;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** The files the generator makes and the names the game calls them by, which nothing else holds together. */
class SoundsTest {
    @ParameterizedTest
    @EnumSource(Sound.class)
    void everySoundIsThereAndCanBePlayed(Sound sound) {
        for (String path : sound.paths()) {
            Wave wave = Wave.read(path);
            assertTrue(wave.seconds() < 3.5, path + " goes on for " + wave.seconds() + " s");
            assertTrue(wave.peak(0, wave.seconds()) < 0.999, path + " is cut off at the top");
            assertTrue(wave.peak(wave.seconds() - 0.001, wave.seconds()) < 0.02, path + " stops with a click");
        }
    }

    @Test
    void everyFileIsUsed() throws Exception {
        Set<String> known = Arrays.stream(Sound.values()).flatMap(sound -> sound.paths().stream()).collect(Collectors.toSet());
        try (Stream<Path> files = Files.list(Path.of(Sounds.class.getResource("/sound").toURI()))) {
            assertEquals(known, files.map(file -> "/sound/" + file.getFileName()).collect(Collectors.toSet()));
        }
    }

    @Test
    void theOnesHeardOftenTakeTurns() {
        String before = Sounds.next(Sound.CANNON);
        for (int i = 0; i < 10; i++) {
            String now = Sounds.next(Sound.CANNON);
            assertNotEquals(before, now);
            before = now;
        }
        assertEquals(Sounds.next(Sound.DICE), Sounds.next(Sound.DICE));
    }

    @Test
    void whatIsOnTheLeftIsHeardOnTheLeft() {
        assertEquals(0, Sounds.side(0.5), 1e-9);
        assertTrue(Sounds.side(0.1) < 0 && Sounds.side(0.9) > 0);
        assertEquals(-Sounds.side(0), Sounds.side(1), 1e-9);
        assertEquals(Sounds.side(1), Sounds.side(1.6), 1e-9, "off the screen is no further than its edge");
        assertTrue(Sounds.side(1) < 1, "never in one ear only");
    }

    @Test
    void nothingIsLouderThanLosingAPieceOfTheShipNorSofterThanAButton() {
        double hit = Wave.read(Sound.HIT.paths().getFirst()).loudest(), button = Wave.read(Sound.BUTTON.paths().getFirst()).loudest();
        for (Sound sound : Sound.values()) {
            double loud = Wave.read(sound.paths().getFirst()).loudest();
            assertTrue(sound == Sound.HIT || loud < hit, sound + " is louder than a hit");
            assertTrue(sound == Sound.BUTTON || loud > button, sound + " is softer than a button");
        }
    }
}
