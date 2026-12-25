package com.tawkit.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.dao.AdminDAO;
import com.tawkit.exception.AuthenticationException;
import com.tawkit.exception.ValidationException;
import com.tawkit.model.Admin;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DatabaseAuthServiceTest {

    @Test
    void creationPremierAdminEtConnexion() throws Exception {
        InMemoryAdminDAO dao = new InMemoryAdminDAO();
        DatabaseAuthService auth = new DatabaseAuthService(dao);

        assertFalse(auth.hasAdmin());
        auth.createFirstAdmin("  imam_admin  ", "Securite2026".toCharArray());
        assertTrue(auth.hasAdmin());

        auth.login("imam_admin", "Securite2026".toCharArray());
        assertTrue(auth.isLoggedIn());

        auth.logout();
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void refuseCreationSiAdminExisteOuChampsInvalides() throws Exception {
        InMemoryAdminDAO dao = new InMemoryAdminDAO();
        DatabaseAuthService auth = new DatabaseAuthService(dao);

        assertThrows(ValidationException.class,
                () -> auth.createFirstAdmin("ab", "Securite2026".toCharArray()));
        assertThrows(ValidationException.class,
                () -> auth.createFirstAdmin("admin_trop_long_pour_la_regle_des_30_caracteres",
                        "Securite2026".toCharArray()));
        assertThrows(ValidationException.class,
                () -> auth.createFirstAdmin("admin", "1234567".toCharArray()));

        auth.createFirstAdmin("admin", "Securite2026".toCharArray());
        assertThrows(ValidationException.class,
                () -> auth.createFirstAdmin("admin2", "Securite2026".toCharArray()));
    }

    @Test
    void signaleEchecSiDaoNeCreePasId() {
        InMemoryAdminDAO dao = new InMemoryAdminDAO();
        dao.setFailCreate(true);
        DatabaseAuthService auth = new DatabaseAuthService(dao);

        assertThrows(ValidationException.class,
                () -> auth.createFirstAdmin("admin", "Securite2026".toCharArray()));
    }

    @Test
    void connexionEchoueAvecIdentifiantOuMotDePasseIncorrect() throws Exception {
        InMemoryAdminDAO dao = new InMemoryAdminDAO();
        DatabaseAuthService auth = new DatabaseAuthService(dao);
        auth.createFirstAdmin("admin", "Securite2026".toCharArray());

        assertThrows(AuthenticationException.class,
                () -> auth.login("admin", "MauvaisMdp".toCharArray()));
        assertThrows(AuthenticationException.class,
                () -> auth.login("autre", "Securite2026".toCharArray()));
        assertFalse(auth.isLoggedIn());
    }

    @Test
    void changementMotDePasseMetAJourLeHashEnBase() throws Exception {
        InMemoryAdminDAO dao = new InMemoryAdminDAO();
        DatabaseAuthService auth = new DatabaseAuthService(dao);
        auth.createFirstAdmin("admin", "AncienMdp1".toCharArray());

        assertThrows(AuthenticationException.class,
                () -> auth.changePassword("AncienMdp1".toCharArray(), "NouveauMdp2".toCharArray()));

        auth.login("admin", "AncienMdp1".toCharArray());
        String ancienHash = dao.findByUsername("admin").getPasswordHash();

        assertThrows(AuthenticationException.class,
                () -> auth.changePassword("FauxMdp123".toCharArray(), "NouveauMdp2".toCharArray()));
        assertThrows(ValidationException.class,
                () -> auth.changePassword("AncienMdp1".toCharArray(), "court".toCharArray()));

        auth.changePassword("AncienMdp1".toCharArray(), "NouveauMdp2".toCharArray());
        assertNotEquals(ancienHash, dao.findByUsername("admin").getPasswordHash());

        auth.logout();
        assertThrows(AuthenticationException.class,
                () -> auth.login("admin", "AncienMdp1".toCharArray()));
        auth.login("admin", "NouveauMdp2".toCharArray());
        assertTrue(auth.isLoggedIn());
    }

    private static final class InMemoryAdminDAO extends AdminDAO {
        private final Map<String, Admin> admins = new HashMap<>();
        private int nextId = 1;
        private boolean failCreate = false;

        void setFailCreate(boolean failCreate) {
            this.failCreate = failCreate;
        }

        @Override
        public Admin findByUsername(String username) {
            return admins.get(username);
        }

        @Override
        public void create(Admin admin) {
            if (failCreate) {
                return;
            }
            admin.setId(nextId++);
            admins.put(admin.getUsername(), admin);
        }

        @Override
        public void updatePassword(Admin admin) {
            admins.put(admin.getUsername(), admin);
        }

        @Override
        public boolean exists() {
            return !admins.isEmpty();
        }
    }
}
