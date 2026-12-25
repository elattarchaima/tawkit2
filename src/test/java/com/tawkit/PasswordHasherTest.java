package com.tawkit;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.util.PasswordHasher;
import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    @Test
    void bonMotDePasseAccepte() {
        String sel = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash("secret123".toCharArray(), sel);
        assertTrue(PasswordHasher.verify("secret123".toCharArray(), sel, hash));
    }

    @Test
    void mauvaisMotDePasseRefuse() {
        String sel = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash("secret123".toCharArray(), sel);
        assertFalse(PasswordHasher.verify("autre".toCharArray(), sel, hash));
    }

    @Test
    void memeMotDePasseDeuxHashDifferents() {
        String h1 = PasswordHasher.hash("secret123".toCharArray(), PasswordHasher.generateSalt());
        String h2 = PasswordHasher.hash("secret123".toCharArray(), PasswordHasher.generateSalt());
        assertNotEquals(h1, h2);
    }
}