package com.tawkit.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Villes : recherche dans les villes fournies et dans celles ajoutées par l'administrateur. */
class VillesTest {

    @Test
    void villeAjouteeTrouveeParSonNomFrancaisOuArabe() {
        Villes.definirChargeur(() -> List.of(new Villes.Ville("Ain Leuh", "عين اللوح", 33.29, -5.34, true)));
        try {
            Villes.Ville v = Villes.chercher("aïn-leuh");
            assertEquals("Ain Leuh", v.nom());
            assertTrue(v.ajoutee());
            assertEquals(v, Villes.chercher("عين اللوح"));
            assertEquals("عين اللوح", Villes.nomArabe("Ain Leuh"));
            assertEquals(Villes.MAROC.size() + 1, Villes.toutes().size());
            assertEquals("Rabat", Villes.chercher("rabat").nom());   // les villes fournies restent
        } finally {
            Villes.definirChargeur(null);
        }
        assertNull(Villes.chercher("Ain Leuh"));
    }
}
