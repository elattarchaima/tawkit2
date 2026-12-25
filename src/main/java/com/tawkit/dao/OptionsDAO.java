package com.tawkit.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/** Lit et écrit les réglages simples (clé / valeur) de la table app_option. */
public class OptionsDAO {

    /** Toutes les options enregistrées. */
    public Map<String, String> lireTout() {
        Map<String, String> options = new HashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT cle, valeur FROM app_option");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                options.put(rs.getString("cle"), rs.getString("valeur"));
            }
        } catch (SQLException e) {
            System.err.println("Erreur OptionsDAO.lireTout : " + e.getMessage());
        }
        return options;
    }

    /** Enregistre plusieurs options d'un coup, dans une seule transaction (tout ou rien, ENF-07). */
    public void enregistrer(Map<String, String> options) {
        String sql = "INSERT OR REPLACE INTO app_option (cle, valeur) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Map.Entry<String, String> e : options.entrySet()) {
                    ps.setString(1, e.getKey());
                    ps.setString(2, e.getValue() == null ? "" : e.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Erreur OptionsDAO.enregistrer : " + e.getMessage());
        }
    }
}
