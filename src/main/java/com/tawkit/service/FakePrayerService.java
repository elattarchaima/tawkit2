package com.tawkit.service;

import java.time.LocalTime;
import java.util.List;

/** Faux service : données fictives pour tester l'affichage (§12.2). */
public class FakePrayerService {

    public List<String> names() {
        return List.of("Fajr", "Dohr", "Asr", "Maghrib", "Icha");
    }

    public List<LocalTime> times() {
        return List.of(LocalTime.of(6, 12), LocalTime.of(12, 45),
                LocalTime.of(15, 20), LocalTime.of(17, 35), LocalTime.of(19, 5));
    }

    public String mosqueName() {
        return "Ma mosquée";
    }

    public String city() {
        return "Rabat";
    }

    /** Durée d'affichage de chaque message, en secondes (EF-D24). */
    public int messageDurationSeconds() {
        return 8;
    }

    /** Messages actifs. TEST uniquement : aucun contenu religieux réel. */
    public List<MessageItem> messages() {
        return List.of(
            new MessageItem("HADITH", "TEST : texte court pour vérifier l'affichage.",
                    "TEST - source à renseigner"),
            new MessageItem("VERSE", "TEST : message un peu plus long pour vérifier que le texte passe "
                    + "à la ligne et reste lisible quand la phrase est étendue sur plusieurs lignes "
                    + "dans le bandeau, sans jamais déborder de l'écran.",
                    "TEST - référence à renseigner"),
            new MessageItem("ANNOUNCEMENT", "TEST : annonce de la mosquée.", "")
        );
    }
}