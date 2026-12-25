package com.tawkit;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Base64;

import com.tawkit.dao.AdminDAO;
import com.tawkit.dao.DatabaseConnection;
import com.tawkit.dao.MessageDAO;
import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.PrayerDAO;
import com.tawkit.dao.SettingsDAO;
import com.tawkit.model.Admin;
import com.tawkit.model.AppSettings;
import com.tawkit.model.DisplaySettings;
import com.tawkit.model.Message;
import com.tawkit.model.MessageType;
import com.tawkit.model.Mosque;
import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import com.tawkit.model.PrayerType;

/** Test console des DAO : on vérifie que tout s'enregistre et se relit correctement. */
public class MainTest {

    public static void main(String[] args) {
        System.out.println("===== TEST DE LA BASE TAWKIT =====");

        DatabaseConnection.initDatabase();

        testMosque();
        testPrayer();
        testAdmin();
        testMessage();
        testSettings();

        System.out.println("\n===== FIN DES TESTS =====");
    }

    // ---------------------------------------------------------------
    private static void testMosque() {
        System.out.println("\n--- Test MosqueDAO ---");
        MosqueDAO dao = new MosqueDAO();

        Mosque m = dao.find();
        System.out.println("Lecture : " + m);
        String oldName = m.getName();
        String oldCity = m.getCity();
        String oldAddress = m.getAddress();
        String oldCountry = m.getCountry();
        double oldLat = m.getLatitude();
        double oldLon = m.getLongitude();
        String oldTz = m.getTimezone();

        m.updateInfo("Mosquée Al Nour", "Rabat", "12 rue Exemple", "Maroc",
                34.0209, -6.8416, "Africa/Casablanca");
        dao.update(m);
        System.out.println("Après modification : " + dao.find());

        m.updateInfo(oldName, oldCity, oldAddress, oldCountry, oldLat, oldLon, oldTz);
        dao.update(m);
    }

    // ---------------------------------------------------------------
    private static void testPrayer() {
        System.out.println("\n--- Test PrayerDAO ---");
        PrayerDAO dao = new PrayerDAO();
        LocalDate date = LocalDate.of(2026, 11, 20);

        // On nettoie d'abord pour pouvoir relancer le test plusieurs fois
        PrayerSchedule ancien = dao.findByDate(date);
        if (ancien != null) {
            dao.delete(ancien.getId());
        }

        // 1) Ajout
        PrayerSchedule s = new PrayerSchedule(date,
                LocalTime.of(5, 45), LocalTime.of(13, 10), LocalTime.of(15, 55),
                LocalTime.of(18, 5), LocalTime.of(19, 30), PrayerSource.MANUAL);
        dao.save(s);
        System.out.println("Ajout : id = " + s.getId());

        // 2) Lecture
        PrayerSchedule lu = dao.findByDate(date);
        System.out.println("Lecture : " + lu);
        System.out.println("Heure d'Asr : " + lu.getPrayerTime(PrayerType.ASR));

        // 3) Modification
        lu.setFajr(LocalTime.of(5, 50));
        lu.setSource(PrayerSource.CORRECTED);
        dao.update(lu);
        System.out.println("Après modification : " + dao.findByDate(date));

        // 4) Horaires invalides (Fajr après Dohr) -> doit afficher une erreur
        System.out.println("Test horaires invalides (erreur attendue) :");
        PrayerSchedule faux = new PrayerSchedule(date.plusDays(1),
                LocalTime.of(14, 0), LocalTime.of(13, 10), LocalTime.of(15, 55),
                LocalTime.of(18, 5), LocalTime.of(19, 30), PrayerSource.MANUAL);
        dao.save(faux);

        // 5) Doublon de date (RG-01) -> doit afficher une erreur
        System.out.println("Test doublon de date (erreur attendue) :");
        PrayerSchedule doublon = new PrayerSchedule(date,
                LocalTime.of(5, 45), LocalTime.of(13, 10), LocalTime.of(15, 55),
                LocalTime.of(18, 5), LocalTime.of(19, 30), PrayerSource.MANUAL);
        dao.save(doublon);

        // 6) Listes
        System.out.println("Nombre total d'horaires : " + dao.findAll().size());
        System.out.println("Horaires de novembre 2026 : " + dao.findByMonth(2026, 11).size());

        // 7) Suppression
        dao.delete(lu.getId());
        System.out.println("Après suppression : " + dao.findByDate(date) + " (null attendu)");
    }

    // ---------------------------------------------------------------
    private static void testAdmin() {
        System.out.println("\n--- Test AdminDAO ---");
        AdminDAO dao = new AdminDAO();

        Admin a = dao.findByUsername("admin_test");
        if (a == null) {
            String salt = genererSel();
            a = new Admin("admin_test", hasher("motdepasse123", salt), salt);
            dao.create(a);
            System.out.println("Création : " + a);
        } else {
            System.out.println("Déjà présent : " + a);
        }

        System.out.println("Un admin existe ? " + dao.exists());

        // Changement de mot de passe
        String nouveauSel = genererSel();
        a.changePassword(hasher("nouveau456", nouveauSel), nouveauSel);
        dao.updatePassword(a);

        // Vérification : on relit l'admin et on compare les hash
        Admin relu = dao.findByUsername("admin_test");
        boolean ok = hasher("nouveau456", relu.getSalt()).equals(relu.getPasswordHash());
        System.out.println("Nouveau mot de passe valide ? " + ok);
        boolean faux = hasher("mauvais", relu.getSalt()).equals(relu.getPasswordHash());
        System.out.println("Mauvais mot de passe accepté ? " + faux + " (false attendu)");
    }

    // ---------------------------------------------------------------
    private static void testMessage() {
        System.out.println("\n--- Test MessageDAO ---");
        MessageDAO dao = new MessageDAO();

        Message m = new Message(MessageType.ANNOUNCEMENT,
                "Cours du vendredi après la prière d'Icha", "Comité de la mosquée", true);
        dao.save(m);
        System.out.println("Ajout : id = " + m.getId());

        System.out.println("Tous les messages (" + dao.findAll().size() + ") :");
        for (Message msg : dao.findAll()) {
            System.out.println("  " + msg);
        }
        System.out.println("Messages actifs : " + dao.findActive().size());

        // Désactivation : le message reste en base mais n'est plus actif (RG-07)
        m.deactivate();
        dao.update(m);
        System.out.println("Messages actifs après désactivation : " + dao.findActive().size());
        System.out.println("Messages total (inchangé) : " + dao.findAll().size());

        dao.delete(m.getId());
        System.out.println("Messages total après suppression : " + dao.findAll().size());
    }

    // ---------------------------------------------------------------
    private static void testSettings() {
        System.out.println("\n--- Test SettingsDAO ---");
        SettingsDAO dao = new SettingsDAO();

        // Réglages d'affichage
        DisplaySettings d = dao.loadDisplaySettings();
        System.out.println("Affichage (départ) : " + d);

        d.setTheme("CLAIR");
        d.setBackgroundColor("#FFFFFF");
        d.setTextColor("#000000");
        d.setShowHijriDate(false);
        d.setShowGregorianDate(false);
        d.setShowWeekday(false);
        d.setShowCountdown(false);
        d.setMessageDuration(20);
        dao.saveDisplaySettings(d);
        System.out.println("Affichage (modifié) : " + dao.loadDisplaySettings());

        d.resetDefaults();
        dao.saveDisplaySettings(d);
        System.out.println("Affichage (par défaut) : " + dao.loadDisplaySettings());

        // Paramètres généraux
        AppSettings p = dao.loadAppSettings();
        System.out.println("Paramètres (départ) : " + p);

        p.updateSettings("12h", "fr", 1);
        dao.saveAppSettings(p);
        System.out.println("Paramètres (modifiés) : " + dao.loadAppSettings());

        p.updateSettings("24h", "fr", 0);
        dao.saveAppSettings(p);
        System.out.println("Paramètres (remis) : " + dao.loadAppSettings());
    }

    // ---------------------------------------------------------------

    private static String genererSel() {
        byte[] octets = new byte[16];
        new SecureRandom().nextBytes(octets);
        return Base64.getEncoder().encodeToString(octets);
    }

    private static String hasher(String motDePasse, String sel) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest((sel + motDePasse).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
