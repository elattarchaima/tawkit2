package com.tawkit.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import org.junit.jupiter.api.Test;

/** Tests de la langue de l'application (français, arabe, anglais). */
class I18nTest {

    @Test
    void lesTroisFichiersOntLesMemesCles() throws Exception {
        Properties fr = lire("messages.properties");
        Properties ar = lire("messages_ar.properties");
        Properties en = lire("messages_en.properties");
        assertFalse(fr.isEmpty());
        assertEquals(fr.keySet(), ar.keySet());
        assertEquals(fr.keySet(), en.keySet());
    }

    @Test
    void choixDeLaLangue() {
        I18n.setLangue("ar");
        assertTrue(I18n.droiteAGauche());
        assertEquals("الفجر", I18n.t("priere.FAJR"));
        I18n.setLangue("en");
        assertFalse(I18n.droiteAGauche());
        assertEquals("Isha", I18n.t("priere.ICHA"));
        I18n.setLangue("xx");   // code inconnu : français
        assertEquals("fr", I18n.langue());
        assertEquals("Icha", I18n.t("priere.ICHA"));
        I18n.setLangue("fr");
    }

    @Test
    void parametresEtApostrophes() {
        I18n.setLangue("fr");
        assertEquals("Iqama : Dohr", I18n.t("d.iqama", "Dohr"));
        assertEquals("Aucun horaire aujourd'hui", I18n.t("d.aucunHoraire"));
        assertEquals("cle.absente", I18n.t("cle.absente"));
    }

    private static Properties lire(String nom) throws Exception {
        Properties p = new Properties();
        try (InputStreamReader r = new InputStreamReader(
                I18nTest.class.getResourceAsStream("/i18n/" + nom), StandardCharsets.UTF_8)) {
            p.load(r);
        }
        return p;
    }
}
