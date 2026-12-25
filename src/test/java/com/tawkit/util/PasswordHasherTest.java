package com.tawkit.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Mot de passe : hash PBKDF2 avec sel. */
class PasswordHasherTest {

    @Test
    void verifierAccepteLeBonMotDePasseEtRefuseUnFaux() {
        String sel = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash("admin1234".toCharArray(), sel);
        assertTrue(PasswordHasher.verify("admin1234".toCharArray(), sel, hash));
        assertFalse(PasswordHasher.verify("admin1235".toCharArray(), sel, hash));
    }

    @Test
    void memeMotDePasseAvecDeuxSelsDonneDeuxHashDifferents() {
        String sel1 = PasswordHasher.generateSalt();
        String sel2 = PasswordHasher.generateSalt();
        assertNotEquals(sel1, sel2);
        assertNotEquals(PasswordHasher.hash("admin1234".toCharArray(), sel1),
                PasswordHasher.hash("admin1234".toCharArray(), sel2));
    }

    @Test
    void memeMotDePasseEtMemeSelDonnentLeMemeHash() {
        String sel = PasswordHasher.generateSalt();
        assertEquals(PasswordHasher.hash("admin1234".toCharArray(), sel),
                PasswordHasher.hash("admin1234".toCharArray(), sel));
    }
}
