package com.tawkit.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;

public class PrayerDAO {

    // Les heures sont stockées en texte "HH:mm" (24 h), les dates en "yyyy-MM-dd"
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    /** Retourne les horaires d'une date, ou null si aucun horaire n'existe (RG-03). */
    public PrayerSchedule findByDate(LocalDate date) {
        String sql = "SELECT * FROM prayer_schedule WHERE date = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, date.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return lireLigne(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur PrayerDAO.findByDate : " + e.getMessage());
        }
        return null;
    }

    /** Retourne tous les horaires, triés par date. */
    public List<PrayerSchedule> findAll() {
        List<PrayerSchedule> liste = new ArrayList<>();
        String sql = "SELECT * FROM prayer_schedule ORDER BY date";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                liste.add(lireLigne(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur PrayerDAO.findAll : " + e.getMessage());
        }
        return liste;
    }

    /** Retourne les horaires d'un mois donné (pour le filtre par mois, EF-A09). */
    public List<PrayerSchedule> findByMonth(int annee, int mois) {
        List<PrayerSchedule> liste = new ArrayList<>();
        String sql = "SELECT * FROM prayer_schedule WHERE date LIKE ? ORDER BY date";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, String.format("%04d-%02d-%%", annee, mois));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lireLigne(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur PrayerDAO.findByMonth : " + e.getMessage());
        }
        return liste;
    }

    /** Ajoute les horaires d'une date. Refuse les horaires invalides ou déjà existants. */
    public void save(PrayerSchedule schedule) {
        if (!schedule.validateTimes()) {
            System.err.println("PrayerDAO.save : horaires invalides (ordre Fajr < Dohr < Asr < Maghrib < Icha).");
            return;
        }
        String sql = "INSERT INTO prayer_schedule (mosque_id, date, fajr, dohr, asr, maghrib, icha, source, sunrise) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            remplirRequete(ps, schedule);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    schedule.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur PrayerDAO.save : " + e.getMessage());
        }
    }

    /** Modifie les horaires existants (identifiés par leur id). */
    public void update(PrayerSchedule schedule) {
        if (!schedule.validateTimes()) {
            System.err.println("PrayerDAO.update : horaires invalides (ordre Fajr < Dohr < Asr < Maghrib < Icha).");
            return;
        }
        String sql = "UPDATE prayer_schedule SET mosque_id = ?, date = ?, fajr = ?, dohr = ?, "
                + "asr = ?, maghrib = ?, icha = ?, source = ?, sunrise = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            remplirRequete(ps, schedule);
            ps.setInt(10, schedule.getId());
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erreur PrayerDAO.update : " + e.getMessage());
        }
    }

    /** Supprime les horaires d'un jour (la confirmation se fait dans l'interface). */
    public void delete(int id) {
        String sql = "DELETE FROM prayer_schedule WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erreur PrayerDAO.delete : " + e.getMessage());
        }
    }

    // ---------- méthodes privées ----------

    /** Remplit les 9 premiers paramètres (utilisé par save et update). */
    private void remplirRequete(PreparedStatement ps, PrayerSchedule s) throws SQLException {
        ps.setInt(1, s.getMosqueId());
        ps.setString(2, s.getDate().toString());
        ps.setString(3, s.getFajr().format(HEURE));
        ps.setString(4, s.getDohr().format(HEURE));
        ps.setString(5, s.getAsr().format(HEURE));
        ps.setString(6, s.getMaghrib().format(HEURE));
        ps.setString(7, s.getIcha().format(HEURE));
        ps.setString(8, s.getSource().name());
        ps.setString(9, s.getSunrise() == null ? null : s.getSunrise().format(HEURE));
    }

    /** Transforme la ligne courante du ResultSet en objet PrayerSchedule. */
    private PrayerSchedule lireLigne(ResultSet rs) throws SQLException {
        PrayerSchedule s = new PrayerSchedule();
        s.setId(rs.getInt("id"));
        s.setMosqueId(rs.getInt("mosque_id"));
        s.setDate(LocalDate.parse(rs.getString("date")));
        s.setFajr(LocalTime.parse(rs.getString("fajr")));
        s.setDohr(LocalTime.parse(rs.getString("dohr")));
        s.setAsr(LocalTime.parse(rs.getString("asr")));
        s.setMaghrib(LocalTime.parse(rs.getString("maghrib")));
        s.setIcha(LocalTime.parse(rs.getString("icha")));
        s.setSource(PrayerSource.valueOf(rs.getString("source")));
        String chourouk = rs.getString("sunrise");
        s.setSunrise(chourouk == null || chourouk.isBlank() ? null : LocalTime.parse(chourouk));
        return s;
    }
}
