package com.tawkit.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.tawkit.model.Admin;

public class AdminDAO {

    /** Cherche un administrateur par son identifiant. Retourne null s'il n'existe pas. */
    public Admin findByUsername(String username) {
        String sql = "SELECT * FROM admin WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Admin a = new Admin();
                    a.setId(rs.getInt("id"));
                    a.setUsername(rs.getString("username"));
                    a.setPasswordHash(rs.getString("password_hash"));
                    a.setSalt(rs.getString("salt"));
                    return a;
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur AdminDAO.findByUsername : " + e.getMessage());
        }
        return null;
    }

    /** Enregistre le nouveau hash et le nouveau sel d'un administrateur. */
    public void updatePassword(Admin admin) {
        String sql = "UPDATE admin SET password_hash = ?, salt = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, admin.getPasswordHash());
            ps.setString(2, admin.getSalt());
            ps.setInt(3, admin.getId());
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erreur AdminDAO.updatePassword : " + e.getMessage());
        }
    }

    // ---- Méthodes ajoutées (nécessaires à l'assistant du premier lancement, EF-A06) ----

    /** Crée un nouvel administrateur (le hash doit déjà être calculé). */
    public void create(Admin admin) {
        String sql = "INSERT INTO admin (username, password_hash, salt) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, admin.getUsername());
            ps.setString(2, admin.getPasswordHash());
            ps.setString(3, admin.getSalt());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    admin.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur AdminDAO.create : " + e.getMessage());
        }
    }

    /** Vrai si au moins un administrateur existe déjà. */
    public boolean exists() {
        String sql = "SELECT COUNT(*) FROM admin";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            return rs.next() && rs.getInt(1) > 0;

        } catch (SQLException e) {
            System.err.println("Erreur AdminDAO.exists : " + e.getMessage());
        }
        return false;
    }
}
