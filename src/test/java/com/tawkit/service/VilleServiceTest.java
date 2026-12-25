package com.tawkit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tawkit.util.Villes;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class VilleServiceTest {

    @Test
    void uneVilleConnueFournitSesCoordonneesCanonique() {
        Villes.Ville rabat = Villes.chercher("Rabat");
        assertNotNull(rabat);
        assertEquals("Rabat", rabat.nom());
        assertEquals(34.0209, rabat.latitude(), 1e-9);
        assertEquals(-6.8416, rabat.longitude(), 1e-9);
    }

    @Test
    void lesNomsEquivalentsResolventLaMemeVille() {
        assertEquals("Al Hoceima", Villes.chercher("Al Hoceima").nom());
        assertEquals("Al Hoceima", Villes.chercher("Hoceima").nom());
        assertEquals("Al Hoceima", Villes.chercher("el hoceima").nom());
    }

    @Test
    void notificationDesListesPeutEtreEcouteeSurSwing() throws Exception {
        CountDownLatch notification = new CountDownLatch(1);
        AtomicBoolean notifiee = new AtomicBoolean();
        java.beans.PropertyChangeListener listener = evenement -> {
            notifiee.set(VilleService.PROPRIETE_VILLES.equals(evenement.getPropertyName()));
            notification.countDown();
        };
        VilleService.ajouterEcouteur(listener);
        try {
            VilleService.notifierListesVilles();
            notification.await(1, TimeUnit.SECONDS);
            assertTrue(notifiee.get());
        } finally {
            VilleService.retirerEcouteur(listener);
        }
    }
}
