package com.tawkit.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import org.junit.jupiter.api.Test;

class SauvegardeControllerTest {

    @Test
    void refuseUnFichierQuiNEstPasUneSauvegarde() throws Exception {
        Path faux = Files.createTempFile("pas-une-base", ".db");
        Files.writeString(faux, "ceci n'est pas une base SQLite");
        assertFalse(SauvegardeController.estSauvegardeValide(faux));
        assertFalse(SauvegardeController.estSauvegardeValide(faux.resolveSibling("introuvable.db")));
        Files.deleteIfExists(faux);
    }

    @Test
    void accepteUneBaseAvecLesTablesEtUnAdministrateur() throws Exception {
        Path base = Files.createTempFile("sauvegarde", ".db");
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + base); Statement st = c.createStatement()) {
            st.execute("CREATE TABLE mosque (id INTEGER PRIMARY KEY)");
            st.execute("CREATE TABLE prayer_schedule (id INTEGER PRIMARY KEY)");
            st.execute("CREATE TABLE message (id INTEGER PRIMARY KEY)");
            st.execute("CREATE TABLE admin (id INTEGER PRIMARY KEY, username TEXT)");
            assertFalse(SauvegardeController.estSauvegardeValide(base), "sans administrateur : refusée");
            st.execute("INSERT INTO admin (username) VALUES ('admin')");
        }
        assertTrue(SauvegardeController.estSauvegardeValide(base));
        Files.deleteIfExists(base);
    }
}
