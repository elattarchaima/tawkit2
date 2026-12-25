package com.tawkit.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests de l'affichage des messages dans une seule langue. */
class TexteBilingueTest {

    private static final String DOUA = "اللهم افتح لي أبواب رحمتك — Ô Allah, ouvre-moi les portes de Ta miséricorde.";

    @Test
    void uneSeuleLangueSelonLEcran() {
        I18n.setLangue("ar");
        assertEquals("اللهم افتح لي أبواب رحمتك", TexteBilingue.pourLangue(DOUA));
        assertEquals("صحيح مسلم", TexteBilingue.source("Sahih Muslim"));
        I18n.setLangue("fr");
        assertEquals("Ô Allah, ouvre-moi les portes de Ta miséricorde.", TexteBilingue.pourLangue(DOUA));
        assertEquals("Sahih Muslim", TexteBilingue.source("Sahih Muslim"));
        I18n.setLangue("en");
        assertEquals("O Allah, open for me the gates of Your mercy.", TexteBilingue.pourLangue(DOUA));
        I18n.setLangue("fr");
    }

    @Test
    void annonceDAccueilTraduiteEtMessageSimpleInchange() {
        I18n.setLangue("ar");
        assertEquals("مرحباً بكم في المسجد", TexteBilingue.pourLangue("Bienvenue à la mosquée"));
        assertEquals("Prière du vendredi à 13h", TexteBilingue.pourLangue("Prière du vendredi à 13h"));
        I18n.setLangue("en");
        assertEquals("Welcome to the mosque", TexteBilingue.pourLangue("Bienvenue à la mosquée"));
        I18n.setLangue("fr");
    }
}
