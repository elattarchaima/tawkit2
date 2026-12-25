package com.tawkit.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.tawkit.model.AppSettings;
import com.tawkit.model.DisplaySettings;

/** Lit et enregistre les réglages d'affichage et les paramètres généraux (ligne id = 1). */
public class SettingsDAO {

    // ---------- Réglages d'affichage ----------

    public DisplaySettings loadDisplaySettings() {
        String sql = "SELECT * FROM display_settings WHERE id = 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                DisplaySettings s = new DisplaySettings();
                s.setId(rs.getInt("id"));
                s.setTheme(rs.getString("theme"));
                s.setBackgroundColor(rs.getString("background_color"));
                s.setTextColor(rs.getString("text_color"));
                s.setHighlightColor(rs.getString("highlight_color"));
                s.setBackgroundImage(rs.getString("background_image"));
                s.setFontSize(rs.getString("font_size"));
                s.setShowHijriDate(rs.getInt("show_hijri_date") == 1);
                s.setShowMessages(rs.getInt("show_messages") == 1);
                s.setShowMosqueName(rs.getInt("show_mosque_name") == 1);
                s.setShowGregorianDate(rs.getInt("show_gregorian_date") == 1);
                s.setShowWeekday(rs.getInt("show_weekday") == 1);
                s.setShowCountdown(rs.getInt("show_countdown") == 1);
                s.setMessageDuration(rs.getInt("message_duration"));
                return s;
            }
        } catch (SQLException e) {
            System.err.println("Erreur SettingsDAO.loadDisplaySettings : " + e.getMessage());
        }
        return new DisplaySettings();   // valeurs par défaut en cas de problème
    }

    public void saveDisplaySettings(DisplaySettings s) {
        String sql = "UPDATE display_settings SET theme = ?, background_color = ?, text_color = ?, "
                + "highlight_color = ?, background_image = ?, font_size = ?, show_hijri_date = ?, "
                + "show_messages = ?, show_mosque_name = ?, show_gregorian_date = ?, "
                + "show_weekday = ?, show_countdown = ?, message_duration = ? WHERE id = 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, s.getTheme());
            ps.setString(2, s.getBackgroundColor());
            ps.setString(3, s.getTextColor());
            ps.setString(4, s.getHighlightColor());
            ps.setString(5, s.getBackgroundImage());
            ps.setString(6, s.getFontSize());
            ps.setInt(7, s.isShowHijriDate() ? 1 : 0);
            ps.setInt(8, s.isShowMessages() ? 1 : 0);
            ps.setInt(9, s.isShowMosqueName() ? 1 : 0);
            ps.setInt(10, s.isShowGregorianDate() ? 1 : 0);
            ps.setInt(11, s.isShowWeekday() ? 1 : 0);
            ps.setInt(12, s.isShowCountdown() ? 1 : 0);
            ps.setInt(13, s.getMessageDuration());
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erreur SettingsDAO.saveDisplaySettings : " + e.getMessage());
        }
    }

    // ---------- Paramètres généraux ----------

    public AppSettings loadAppSettings() {
        String sql = "SELECT * FROM app_settings WHERE id = 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                AppSettings s = new AppSettings();
                s.setId(rs.getInt("id"));
                s.setTimeFormat(rs.getString("time_format"));
                s.setLanguage(rs.getString("language"));
                s.setHijriOffset(rs.getInt("hijri_offset"));
                return s;
            }
        } catch (SQLException e) {
            System.err.println("Erreur SettingsDAO.loadAppSettings : " + e.getMessage());
        }
        return new AppSettings();   // valeurs par défaut en cas de problème
    }

    public void saveAppSettings(AppSettings s) {
        String sql = "UPDATE app_settings SET time_format = ?, language = ?, hijri_offset = ? WHERE id = 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, s.getTimeFormat());
            ps.setString(2, s.getLanguage());
            ps.setInt(3, s.getHijriOffset());
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erreur SettingsDAO.saveAppSettings : " + e.getMessage());
        }
    }
}
