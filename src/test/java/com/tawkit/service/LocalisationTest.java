package com.tawkit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.ZoneId;
import org.junit.jupiter.api.Test;

/** Localisation : lecture des réponses des services, ville la plus proche, fuseau horaire. */
class LocalisationTest {

    @Test
    void lectureDesDeuxServices() {
        Localisation.Position a = Localisation.lireReponse(
                "{\"success\":true,\"city\":\"Fes\",\"latitude\":34.0331,\"longitude\":-5.0003,"
                + "\"timezone\":{\"id\":\"Africa/Casablanca\",\"utc\":\"+01:00\"}}");
        assertEquals("Fes", a.ville());
        assertEquals(34.0331, a.latitude(), 1e-9);
        assertEquals("Africa/Casablanca", a.fuseau());
        Localisation.Position b = Localisation.lireReponse(
                "{\"city\":\"Ifrane\",\"latitude\":33.53,\"longitude\":-5.11,\"timezone\":\"Africa/Casablanca\"}");
        assertEquals("Ifrane", b.ville());
        assertEquals(-5.11, b.longitude(), 1e-9);
        assertNull(Localisation.lireReponse("{\"success\":false,\"message\":\"Reserved range\"}"));
    }

    @Test
    void villeLaPlusProcheAMoinsDe30Km() {
        assertEquals("Fes", Localisation.villeLaPlusProche(34.05, -5.0).nom());       // quelques km de Fès
        assertEquals("Ifrane", Localisation.villeLaPlusProche(33.53, -5.11).nom());
        assertNull(Localisation.villeLaPlusProche(48.85, 2.35));                       // Paris : aucune ville proche
        assertEquals(87, Localisation.distanceKm(34.0209, -6.8416, 33.5731, -7.5898), 3);   // Rabat → Casablanca
    }

    @Test
    void fuseauHoraireDifferentDeLOrdinateur() {
        assertFalse(Localisation.fuseauDifferent("UTC", ZoneId.of("UTC")));
        assertTrue(Localisation.fuseauDifferent("Asia/Tokyo", ZoneId.of("UTC")));
        assertFalse(Localisation.fuseauDifferent("", ZoneId.of("UTC")));
    }
}
