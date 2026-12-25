package com.tawkit.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.tawkit.model.Mosque;

public class MosqueDAO {

    /** Retourne la mosquée (il n'y en a qu'une), ou null en cas de problème. */
    public Mosque find() {
        String sql = "SELECT * FROM mosque ORDER BY id LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                Mosque m = new Mosque();
                m.setId(rs.getInt("id"));
                m.setName(rs.getString("name"));
                m.setCity(rs.getString("city"));
                m.setAddress(rs.getString("address"));
                m.setCountry(rs.getString("country"));
                m.setLatitude(rs.getDouble("latitude"));
                m.setLongitude(rs.getDouble("longitude"));
                m.setTimezone(rs.getString("timezone"));
                return m;
            }
        } catch (SQLException e) {
            System.err.println("Erreur MosqueDAO.find : " + e.getMessage());
        }
        return null;
    }

    /** Enregistre les nouvelles informations de la mosquée. */
    public void update(Mosque mosque) {
        String sql = "UPDATE mosque SET name = ?, city = ?, address = ?, country = ?, "
                + "latitude = ?, longitude = ?, timezone = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, mosque.getName());
            ps.setString(2, mosque.getCity());
            ps.setString(3, mosque.getAddress());
            ps.setString(4, mosque.getCountry());
            ps.setDouble(5, mosque.getLatitude());
            ps.setDouble(6, mosque.getLongitude());
            ps.setString(7, mosque.getTimezone());
            ps.setInt(8, mosque.getId());
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erreur MosqueDAO.update : " + e.getMessage());
        }
    }
}
