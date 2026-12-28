package it.polimi.ingsw.view.gui.sound;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.BufferedInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;

import static org.junit.jupiter.api.Assertions.*;

/** What can be told of a piece of music without hearing it. */
class MusicTest {
    @ParameterizedTest
    @EnumSource(Music.Track.class)
    void itGoesRoundWithoutASeamAndStaysInTheBackground(Music.Track track) throws Exception {
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(Music.class.getResourceAsStream(track.path())))) {
            assertEquals(2, in.getFormat().getChannels());
            assertTrue(in.getFrameLength() / in.getFormat().getFrameRate() > 80, "it comes round again too soon");
            ShortBuffer sound = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
            int many = sound.remaining();
            double sum = 0, step = 0;
            for (int i = 0; i < many; i++) {
                double v = sound.get(i) / 32768.0;
                sum += v * v;
                step = i < 2 ? step : Math.max(step, Math.abs(v - sound.get(i - 2) / 32768.0));
            }
            for (int side = 0; side < 2; side++) {
                double seam = Math.abs(sound.get(side) - sound.get(many - 2 + side)) / 32768.0;
                assertTrue(seam < step / 4, "it clicks when it starts over: a step of " + seam);
            }
            double loud = Math.sqrt(sum / many);
            assertTrue(loud > 0.04 && loud < 0.12, "it is not as loud as the others: " + loud);
        }
    }
}
