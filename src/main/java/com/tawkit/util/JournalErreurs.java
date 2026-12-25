package com.tawkit.util;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Journal des erreurs (EF-T02, ENF-09) : tout ce qui est écrit sur System.err
 * (erreurs des DAO, exceptions non prévues) est aussi enregistré dans
 * ~/.tawkit/logs/tawkit.log. Le fichier est limité à 1 Mo : au-delà,
 * il est renommé en tawkit.log.old au lancement suivant.
 */
public final class JournalErreurs {

    private static final long TAILLE_MAX = 1024L * 1024L;   // 1 Mo
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static boolean installe = false;

    private JournalErreurs() {
    }

    /** Retourne le chemin du fichier journal. */
    public static Path fichier() {
        return Path.of(System.getProperty("user.home"), ".tawkit", "logs", "tawkit.log");
    }

    /** À appeler une seule fois, au démarrage de l'application. Ne plante jamais. */
    public static synchronized void installer() {
        if (installe) {
            return;
        }
        try {
            Path journal = fichier();
            Files.createDirectories(journal.getParent());
            if (Files.exists(journal) && Files.size(journal) > TAILLE_MAX) {
                Files.move(journal, journal.resolveSibling("tawkit.log.old"), StandardCopyOption.REPLACE_EXISTING);
            }
            OutputStream fichierJournal = new FileOutputStream(journal.toFile(), true);
            PrintStream console = System.err;
            PrintStream double_ = new PrintStream(new OutputStream() {
                @Override
                public void write(int b) throws IOException {
                    console.write(b);
                    fichierJournal.write(b);
                }

                @Override
                public void write(byte[] b, int off, int len) throws IOException {
                    console.write(b, off, len);
                    fichierJournal.write(b, off, len);
                }

                @Override
                public void flush() throws IOException {
                    console.flush();
                    fichierJournal.flush();
                }
            }, true, StandardCharsets.UTF_8);
            System.setErr(double_);

            Thread.setDefaultUncaughtExceptionHandler((thread, erreur) -> {
                System.err.println("[" + LocalDateTime.now().format(HORODATAGE) + "] Erreur inattendue ("
                        + thread.getName() + ") :");
                erreur.printStackTrace();
            });

            fichierJournal.write(("[" + LocalDateTime.now().format(HORODATAGE) + "] Démarrage de Tawkit Desktop"
                    + System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
            installe = true;
        } catch (IOException | SecurityException e) {
            // Sans journal, l'application doit quand même fonctionner (EF-T02)
            System.err.println("Journal des erreurs indisponible : " + e.getMessage());
        }
    }
}
