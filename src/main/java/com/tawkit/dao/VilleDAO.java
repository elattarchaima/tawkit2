package com.tawkit.dao;

import com.tawkit.util.Villes;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Villes ajoutées par l'administrateur (table ville). */
public class VilleDAO {

    /** Toutes les villes ajoutées, par ordre alphabétique. */
    public List<Villes.Ville> lister() {
        List<Villes.Ville> villes = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT nom, nom_ar, latitude, longitude FROM ville ORDER BY nom COLLATE NOCASE");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                villes.add(new Villes.Ville(rs.getString("nom"), rs.getString("nom_ar"),
                        rs.getDouble("latitude"), rs.getDouble("longitude"), true));
            }
        } catch (SQLException e) {
            System.err.println("Erreur VilleDAO.lister : " + e.getMessage());
        }
        return villes;
    }

    /** Ajoute une ville ; false si l'enregistrement échoue (nom déjà pris, valeurs hors limites). */
    public boolean ajouter(String nom, String nomArabe, double latitude, double longitude) {
        if (nom == null || nom.trim().length() < 2 || !Villes.auMaroc(latitude, longitude)) {
            return false;
        }
        String sql = "INSERT INTO ville (nom, nom_ar, latitude, longitude) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nom.trim());
            ps.setString(2, nomArabe == null || nomArabe.isBlank() ? null : nomArabe.trim());
            ps.setDouble(3, latitude);
            ps.setDouble(4, longitude);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Erreur VilleDAO.ajouter : " + e.getMessage());
            return false;
        } finally {
            Villes.oublier();
        }
    }

    /** Supprime une ville ajoutée (les villes fournies ne sont pas dans cette table). */
    public boolean supprimer(String nom) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM ville WHERE nom = ?")) {
            ps.setString(1, nom);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur VilleDAO.supprimer : " + e.getMessage());
            return false;
        } finally {
            Villes.oublier();
        }
    }
}
