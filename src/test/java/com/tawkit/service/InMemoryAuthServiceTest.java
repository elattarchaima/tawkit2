package com.tawkit.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.exception.AuthenticationException;
import com.tawkit.exception.ValidationException;
import org.junit.jupiter.api.Test;

class InMemoryAuthServiceTest {

    @Test
    void aucunAdminAuDepart() {
        InMemoryAuthService auth = new InMemoryAuthService();
        assertFalse(auth.hasAdmin());
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void creePremierAdminEtRefuseDoublon() throws Exception {
        InMemoryAuthService auth = new InMemoryAuthService();
        auth.createFirstAdmin("admin", "motdepasse123".toCharArray());

        assertTrue(auth.hasAdmin());
        assertThrows(ValidationException.class,
                () -> auth.createFirstAdmin("autre", "motdepasse123".toCharArray()));
    }

    @Test
    void valideIdentifiantEtMotDePasseALaCreation() {
        InMemoryAuthService auth = new InMemoryAuthService();

        assertThrows(ValidationException.class,
                () -> auth.createFirstAdmin("ab", "motdepasse123".toCharArray()));
        assertThrows(ValidationException.class,
                () -> auth.createFirstAdmin("admin", "court".toCharArray()));
    }

    @Test
    void connexionEtDeconnexion() throws Exception {
        InMemoryAuthService auth = new InMemoryAuthService();
        auth.createFirstAdmin("admin", "motdepasse123".toCharArray());

        auth.login("admin", "motdepasse123".toCharArray());
        assertTrue(auth.isLoggedIn());

        auth.logout();
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void connexionRefuseeAvecMessageGenerique() throws Exception {
        InMemoryAuthService auth = new InMemoryAuthService();
        auth.createFirstAdmin("admin", "motdepasse123".toCharArray());

        AuthenticationException ex1 = assertThrows(AuthenticationException.class,
                () -> auth.login("inconnu", "motdepasse123".toCharArray()));
        AuthenticationException ex2 = assertThrows(AuthenticationException.class,
                () -> auth.login("admin", "mauvaismdp".toCharArray()));

        assertEquals(ex1.getMessage(), ex2.getMessage());
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void changeMotDePasseAvecVerification() throws Exception {
        InMemoryAuthService auth = new InMemoryAuthService();
        auth.createFirstAdmin("admin", "ancien1234".toCharArray());

        assertThrows(AuthenticationException.class,
                () -> auth.changePassword("ancien1234".toCharArray(), "nouveau123".toCharArray()));

        auth.login("admin", "ancien1234".toCharArray());

        assertThrows(AuthenticationException.class,
                () -> auth.changePassword("faux12345".toCharArray(), "nouveau123".toCharArray()));
        assertThrows(ValidationException.class,
                () -> auth.changePassword("ancien1234".toCharArray(), "court".toCharArray()));

        auth.changePassword("ancien1234".toCharArray(), "nouveau123".toCharArray());
        auth.logout();

        assertThrows(AuthenticationException.class,
                () -> auth.login("admin", "ancien1234".toCharArray()));
        auth.login("admin", "nouveau123".toCharArray());
        assertTrue(auth.isLoggedIn());
    }
}
