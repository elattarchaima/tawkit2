package com.tawkit.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.Test;

/** Lecture de l'adhan : jamais deux voix en même temps, et l'arrêt coupe vraiment. */
class SonTest {

    private static Path wavSilencieux(int secondes) throws Exception {
        AudioFormat f = new AudioFormat(22050, 16, 1, true, false);
        byte[] octets = new byte[22050 * 2 * secondes];
        Path p = Files.createTempFile("adhan-test", ".wav");
        try (AudioInputStream in = new AudioInputStream(new ByteArrayInputStream(octets), f, octets.length / 2)) {
            AudioSystem.write(in, AudioFileFormat.Type.WAVE, p.toFile());
        }
        return p;
    }

    private static long lecturesEnCours() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(t -> t.getName().equals("adhan") && t.isAlive()).count();
    }

    @Test
    void relancerNeDoublePasLeSon() throws Exception {
        Son son = new Son(wavSilencieux(6));
        son.jouer();
        Thread.sleep(200);
        son.jouer();          // relancé (ex. « Tester sur l'écran » pendant l'adhan)
        Thread.sleep(600);
        assertEquals(1, lecturesEnCours(), "une seule voix");
        assertTrue(son.enCours());
        son.arreter();
        Thread.sleep(400);
        assertFalse(son.enCours());
        assertEquals(0, lecturesEnCours(), "plus aucune voix après l'arrêt");
    }
}
