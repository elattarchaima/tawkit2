package com.tawkit.util;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.DecoderException;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

/**
 * Lecteur de l'adhan : fichiers MP3 (décodés avec la bibliothèque JLayer) et WAV (javax.sound).
 * La lecture se fait dans un fil séparé : l'écran continue de tourner, et l'adhan peut être
 * arrêté ou son volume changé à tout moment.
 * Sans carte son, la lecture se fait « en silence » à la bonne vitesse (pas d'erreur).
 */
public final class Son {

    private final Path fichier;
    private boolean mp3;
    private volatile boolean arret;
    /** Numéro de la lecture en cours : une ancienne lecture qui voit un autre numéro s'arrête. */
    private final java.util.concurrent.atomic.AtomicInteger generation = new java.util.concurrent.atomic.AtomicInteger();
    /** Sortie audio de la lecture en cours (coupée tout de suite par arreter()). */
    private volatile Sortie sortieCourante;
    private volatile int volume = 100;
    private volatile Runnable quandTermine;
    private Thread fil;

    /** Prépare le fichier ; lève une exception s'il ne peut pas être lu. */
    public Son(Path fichier) throws IOException {
        this.fichier = fichier;
        String nom = fichier.getFileName().toString().toLowerCase(Locale.ROOT);
        // .mpeg / .mpga : audio de WhatsApp, en fait du MP3
        this.mp3 = nom.endsWith(".mp3") || nom.endsWith(".mpeg") || nom.endsWith(".mpga") || nom.endsWith(".mp2");
        try {
            verifier();
        } catch (IOException e) {
            if (mp3) {
                throw e;
            }
            // extension inconnue ou trompeuse : on essaie de le lire comme un MP3
            mp3 = true;
            try {
                verifier();
            } catch (IOException pasMp3) {
                throw e;
            }
        }
    }

    public Path fichier() {
        return fichier;
    }

    /**
     * Adhan fourni avec l'application : fichier src/main/resources/sons/{nom}.mp3 (ou .wav).
     * Il est copié une fois dans ~/.tawkit/sons pour pouvoir être lu. Retourne "" s'il n'y en a pas.
     */
    public static String adhanFourni(String nom) {
        for (String extension : new String[] {".mp3", ".wav"}) {
            String ressource = "/sons/" + nom + extension;
            try (InputStream in = Son.class.getResourceAsStream(ressource)) {
                if (in == null) {
                    continue;
                }
                Path cible = Path.of(System.getProperty("user.home"), ".tawkit", "sons", "fourni-" + nom + extension);
                byte[] octets = in.readAllBytes();
                if (!Files.isRegularFile(cible) || Files.size(cible) != octets.length) {
                    Files.createDirectories(cible.getParent());
                    Files.write(cible, octets);
                }
                return cible.toAbsolutePath().toString();
            } catch (IOException e) {
                System.err.println("Adhan fourni illisible (" + ressource + ") : " + e.getMessage());
            }
        }
        return "";
    }

    /** Joue le fichier depuis le début (arrête la lecture précédente). */
    public synchronized void jouer() {
        arreter();
        arret = false;
        int numero = generation.incrementAndGet();
        fil = new Thread(() -> lire(numero), "adhan");
        fil.setDaemon(true);
        fil.start();
    }

    /** Arrête la lecture tout de suite. */
    public synchronized void arreter() {
        arret = true;
        generation.incrementAndGet();   // toute lecture déjà lancée s'arrête, même si elle n'a pas encore vu « arret »
        Sortie s = sortieCourante;
        if (s != null) {
            s.couper();                  // débloque l'écriture vers la carte son
        }
        Thread f = fil;
        if (f != null && f != Thread.currentThread()) {
            try {
                f.join(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        fil = null;
    }

    public boolean enCours() {
        Thread f = fil;
        return f != null && f.isAlive() && !arret;
    }

    /** Volume de 0 à 100 %, appliqué immédiatement (même pendant la lecture). */
    public void setVolume(int pourcent) {
        volume = Math.max(0, Math.min(100, pourcent));
    }

    public int getVolume() {
        return volume;
    }

    /** Action appelée quand la lecture se termine (fin du fichier ou arrêt). */
    public void setQuandTermine(Runnable action) {
        quandTermine = action;
    }

    public void fermer() {
        arreter();
    }

    // ---------- lecture ----------

    private void verifier() throws IOException {
        if (mp3) {
            try (InputStream in = new BufferedInputStream(Files.newInputStream(fichier))) {
                Bitstream b = new Bitstream(in);
                try {
                    if (b.readFrame() == null) {
                        throw new IOException("fichier MP3 vide ou invalide");
                    }
                } finally {
                    fermer(b);
                }
            } catch (BitstreamException e) {
                throw new IOException("fichier MP3 invalide", e);
            }
        } else {
            try {
                AudioSystem.getAudioFileFormat(fichier.toFile());
            } catch (UnsupportedAudioFileException e) {
                throw new IOException("format non pris en charge (utilisez un fichier MP3 ou WAV ; "
                        + "convertissez-le en MP3 avec VLC si besoin)", e);
            }
        }
    }

    /** Vrai tant que cette lecture (numéro) doit continuer. */
    private boolean active(int numero) {
        return !arret && generation.get() == numero;
    }

    private void lire(int numero) {
        try {
            if (mp3) {
                lireMp3(numero);
            } else {
                lireWav(numero);
            }
        } catch (Exception e) {
            System.err.println("Lecture de l'adhan impossible : " + e.getMessage());
        } finally {
            sortieCourante = null;
            Runnable fin = quandTermine;
            if (fin != null && generation.get() == numero) {
                fin.run();
            }
        }
    }

    private void lireMp3(int numero) throws IOException, BitstreamException, DecoderException {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(fichier))) {
            Bitstream flux = new Bitstream(in);
            Decoder decodeur = new Decoder();
            Sortie sortie = null;
            try {
                while (active(numero)) {
                    Header entete = flux.readFrame();
                    if (entete == null) {
                        break;   // fin du fichier
                    }
                    SampleBuffer echantillons = (SampleBuffer) decodeur.decodeFrame(entete, flux);
                    if (sortie == null) {
                        sortie = Sortie.ouvrir(new AudioFormat(decodeur.getOutputFrequency(), 16,
                                decodeur.getOutputChannels(), true, false));
                        sortieCourante = sortie;
                    }
                    short[] s = echantillons.getBuffer();
                    int n = echantillons.getBufferLength();
                    byte[] octets = new byte[n * 2];
                    double gain = gain();
                    for (int i = 0; i < n; i++) {
                        int v = (int) Math.round(s[i] * gain);
                        octets[2 * i] = (byte) v;
                        octets[2 * i + 1] = (byte) (v >> 8);
                    }
                    sortie.ecrire(octets, octets.length);
                    flux.closeFrame();
                }
            } finally {
                if (sortie != null) {
                    sortie.fermer(!active(numero));
                }
                fermer(flux);
            }
        }
    }

    private void lireWav(int numero) throws IOException, UnsupportedAudioFileException {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(fichier.toFile())) {
            AudioFormat f = source.getFormat();
            AudioFormat pcm = new AudioFormat(f.getSampleRate(), 16, f.getChannels(), true, false);
            try (AudioInputStream in = AudioSystem.getAudioInputStream(pcm, source)) {
                Sortie sortie = Sortie.ouvrir(pcm);
                sortieCourante = sortie;
                byte[] tampon = new byte[8192];
                try {
                    int lus;
                    while (active(numero) && (lus = in.read(tampon)) > 0) {
                        double gain = gain();
                        for (int i = 0; i + 1 < lus; i += 2) {
                            int v = (int) Math.round((short) ((tampon[i] & 0xFF) | (tampon[i + 1] << 8)) * gain);
                            tampon[i] = (byte) v;
                            tampon[i + 1] = (byte) (v >> 8);
                        }
                        sortie.ecrire(tampon, lus);
                    }
                } finally {
                    sortie.fermer(!active(numero));
                }
            }
        }
    }

    /** Volume perçu : courbe au carré (50 % paraît bien moitié moins fort). */
    private double gain() {
        double v = volume / 100.0;
        return v * v;
    }

    private static void fermer(Bitstream b) {
        try {
            b.close();
        } catch (BitstreamException ignored) {
            // déjà fermé
        }
    }

    /** Sortie audio : la carte son, ou une sortie silencieuse qui respecte la durée du son. */
    private abstract static class Sortie {
        abstract void ecrire(byte[] octets, int longueur);

        abstract void fermer(boolean arretDemande);

        /** Arrêt immédiat demandé depuis un autre fil. */
        abstract void couper();

        static Sortie ouvrir(AudioFormat format) {
            try {
                SourceDataLine ligne = (SourceDataLine) AudioSystem.getLine(new DataLine.Info(SourceDataLine.class, format));
                ligne.open(format);
                ligne.start();
                return new Sortie() {
                    @Override
                    void ecrire(byte[] octets, int longueur) {
                        ligne.write(octets, 0, longueur);
                    }

                    @Override
                    void couper() {
                        ligne.stop();
                        ligne.flush();
                    }

                    @Override
                    void fermer(boolean arretDemande) {
                        if (arretDemande) {
                            ligne.stop();
                            ligne.flush();
                        } else {
                            ligne.drain();
                        }
                        ligne.close();
                    }
                };
            } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
                System.err.println("Pas de sortie audio : lecture silencieuse (" + e.getMessage() + ")");
                double octetsParSeconde = format.getSampleRate() * format.getFrameSize();
                return new Sortie() {
                    @Override
                    void ecrire(byte[] octets, int longueur) {
                        try {
                            Thread.sleep((long) (longueur * 1000.0 / octetsParSeconde));
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                        }
                    }

                    @Override
                    void fermer(boolean arretDemande) {
                        // rien à fermer
                    }

                    @Override
                    void couper() {
                        // rien à couper
                    }
                };
            }
        }
    }
}
