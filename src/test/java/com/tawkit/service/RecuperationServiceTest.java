package com.tawkit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tawkit.dao.OptionsDAO;
import com.tawkit.exception.AuthenticationException;
import com.tawkit.exception.ValidationException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Mot de passe oublié : question secrète. */
class RecuperationServiceTest {

    /** Administrateurs gardés en mémoire. */
    private static final class InMemoryAdminDAO extends com.tawkit.dao.AdminDAO {
        private final Map<String, com.tawkit.model.Admin> admins = new HashMap<>();

        @Override
        public com.tawkit.model.Admin findByUsername(String username) {
            return admins.get(username);
        }

        @Override
        public void create(com.tawkit.model.Admin admin) {
            admin.setId(admins.size() + 1);
            admins.put(admin.getUsername(), admin);
        }

        @Override
        public void updatePassword(com.tawkit.model.Admin admin) {
            admins.put(admin.getUsername(), admin);
        }

        @Override
        public boolean exists() {
            return !admins.isEmpty();
        }
    }

    /** Options gardées en mémoire (pas de base de données). */
    private static final class OptionsEnMemoire extends OptionsDAO {
        final Map<String, String> valeurs = new HashMap<>();

        @Override
        public Map<String, String> lireTout() {
            return new HashMap<>(valeurs);
        }

        @Override
        public void enregistrer(Map<String, String> options) {
            valeurs.putAll(options);
        }
    }

    @Test
    void bonneReponseChangeLeMotDePasse() throws Exception {
        InMemoryAdminDAO admins = new InMemoryAdminDAO();
        new DatabaseAuthService(admins).createFirstAdmin("imam", "Ancien2026".toCharArray());
        OptionsEnMemoire options = new OptionsEnMemoire();
        RecuperationService r = new RecuperationService(options, admins);
        assertFalse(r.estConfiguree());
        r.definir("Le quartier où vous avez grandi", "Sidi Abed".toCharArray());
        assertTrue(r.estConfiguree());
        assertEquals("Le quartier où vous avez grandi", r.question());
        assertFalse(options.valeurs.get(RecuperationService.CLE_REPONSE).contains("abed"), "réponse chiffrée");

        // majuscules, accents, espaces et tirets ne comptent pas
        r.reinitialiser("imam", "SIDI-ÂBED".toCharArray(), "Nouveau2026".toCharArray(), "Nouveau2026".toCharArray());
        DatabaseAuthService auth = new DatabaseAuthService(admins);
        auth.login("imam", "Nouveau2026".toCharArray());
        assertTrue(auth.isLoggedIn());
    }

    @Test
    void mauvaiseReponseOuMotDePasseInvalide() throws Exception {
        InMemoryAdminDAO admins = new InMemoryAdminDAO();
        new DatabaseAuthService(admins).createFirstAdmin("imam", "Ancien2026".toCharArray());
        RecuperationService r = new RecuperationService(new OptionsEnMemoire(), admins);
        r.definir("Question", "bonne".toCharArray());
        assertThrows(AuthenticationException.class, () -> r.reinitialiser("imam", "fausse".toCharArray(),
                "Nouveau2026".toCharArray(), "Nouveau2026".toCharArray()));
        assertThrows(AuthenticationException.class, () -> r.reinitialiser("inconnu", "bonne".toCharArray(),
                "Nouveau2026".toCharArray(), "Nouveau2026".toCharArray()));
        assertThrows(ValidationException.class, () -> r.reinitialiser("imam", "bonne".toCharArray(),
                "court".toCharArray(), "court".toCharArray()));
        assertThrows(ValidationException.class, () -> r.definir("Question", "a".toCharArray()));
        assertThrows(ValidationException.class, () -> r.definir(" ", "réponse".toCharArray()));
        // l'ancien mot de passe marche toujours
        DatabaseAuthService auth = new DatabaseAuthService(admins);
        auth.login("imam", "Ancien2026".toCharArray());
        assertTrue(auth.isLoggedIn());
    }
}
