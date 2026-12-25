package com.tawkit.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.tawkit.model.Message;
import com.tawkit.model.MessageType;

public class MessageDAO {

    /** Retourne tous les messages (actifs ou non). */
    public List<Message> findAll() {
        return lireMessages("SELECT * FROM message ORDER BY id");
    }

    /** Retourne uniquement les messages actifs (RG-07). */
    public List<Message> findActive() {
        return lireMessages("SELECT * FROM message WHERE active = 1 ORDER BY id");
    }

    /** Ajoute un message. */
    public void save(Message message) {
        String sql = "INSERT INTO message (type, text, source, active) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, message.getType().name());
            ps.setString(2, message.getText());
            ps.setString(3, message.getSource());
            ps.setInt(4, message.isActive() ? 1 : 0);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    message.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur MessageDAO.save : " + e.getMessage());
        }
    }

    /** Modifie un message existant (y compris son état actif / inactif). */
    public void update(Message message) {
        String sql = "UPDATE message SET type = ?, text = ?, source = ?, active = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, message.getType().name());
            ps.setString(2, message.getText());
            ps.setString(3, message.getSource());
            ps.setInt(4, message.isActive() ? 1 : 0);
            ps.setInt(5, message.getId());
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erreur MessageDAO.update : " + e.getMessage());
        }
    }

    /** Supprime un message (la confirmation se fait dans l'interface). */
    public void delete(int id) {
        String sql = "DELETE FROM message WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Erreur MessageDAO.delete : " + e.getMessage());
        }
    }

    // ---------- méthode privée ----------

    /** Exécute une requête SELECT sur message et retourne la liste des résultats. */
    private List<Message> lireMessages(String sql) {
        List<Message> liste = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Message m = new Message();
                m.setId(rs.getInt("id"));
                m.setType(MessageType.valueOf(rs.getString("type")));
                m.setText(rs.getString("text"));
                m.setSource(rs.getString("source"));
                m.setActive(rs.getInt("active") == 1);
                liste.add(m);
            }
        } catch (SQLException e) {
            System.err.println("Erreur MessageDAO : " + e.getMessage());
        }
        return liste;
    }
}
