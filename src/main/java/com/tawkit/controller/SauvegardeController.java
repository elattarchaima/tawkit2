package com.tawkit.controller;

import com.tawkit.dao.DatabaseConnection;
import com.tawkit.util.I18n;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JTextArea;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Page « Sauvegarde et restauration » : toute la base dans un seul fichier (clé USB…). */
public class SauvegardeController extends OutilsPage.Colonne {

    private static final List<String> TABLES_REQUISES = List.of("mosque", "prayer_schedule", "admin", "message");

    private final JTextArea messageLabel = OutilsPage.message();

    public SauvegardeController() {
        super(12);
        ajouter(OutilsPage.titre(I18n.t("sauvegarde.01")));
        ajouter(OutilsPage.note(I18n.t("sauvegarde.02")));
        ajouter(OutilsPage.ligne(OutilsPage.boutonVert(I18n.t("sauvegarde.03"), e -> onExporter())));
        ajouter(OutilsPage.separateur());
        ajouter(OutilsPage.titre(I18n.t("sauvegarde.04")));
        ajouter(OutilsPage.note(I18n.t("sauvegarde.05")));
        ajouter(OutilsPage.ligne(OutilsPage.bouton(I18n.t("sauvegarde.06"), e -> onImporter())));
        ajouter(messageLabel);
    }

    private void onExporter() {
        JFileChooser choix = new JFileChooser();
        choix.setAcceptAllFileFilterUsed(false);   // seulement les extensions acceptées
        choix.setDialogTitle(I18n.t("sv.exporter"));
        choix.setSelectedFile(new File(I18n.t("sv.nomFichier") + "-" + LocalDate.now() + ".db"));
        choix.setFileFilter(new FileNameExtensionFilter(I18n.t("sv.filtre"), "db"));
        if (choix.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = choix.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".db")) {
            f = new File(f.getParentFile(), f.getName() + ".db");
        }
        try {
            Files.deleteIfExists(f.toPath());
            try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
                st.execute("VACUUM INTO '" + f.getAbsolutePath().replace("'", "''") + "'");
            }
            OutilsPage.succes(messageLabel, I18n.t("sv.ok", f.getName()));
        } catch (Exception e) {
            OutilsPage.erreur(messageLabel, I18n.t("sv.echec", e.getMessage()));
        }
    }

    private void onImporter() {
        JFileChooser choix = new JFileChooser();
        choix.setAcceptAllFileFilterUsed(false);   // seulement les extensions acceptées
        choix.setDialogTitle(I18n.t("sv.importer"));
        choix.setFileFilter(new FileNameExtensionFilter(I18n.t("sv.filtre"), "db"));
        if (choix.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = choix.getSelectedFile();
        if (!estSauvegardeValide(f.toPath())) {
            OutilsPage.erreur(messageLabel, I18n.t("sv.invalide"));
            return;
        }
        if (!OutilsPage.confirmer(this, I18n.t("sv.confirmer", f.getName()))) {
            return;
        }
        try {
            Path base = DatabaseConnection.cheminBase();
            if (Files.exists(base)) {
                Files.copy(base, base.resolveSibling("tawkit.db.avant-restauration"), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.copy(f.toPath(), base, StandardCopyOption.REPLACE_EXISTING);
            DatabaseConnection.reinitialiser();
            OutilsPage.information(this, I18n.t("sv.restOk"));
            Navigation.fermerPanneau();   // verrouille : le compte a peut-être changé
        } catch (Exception e) {
            OutilsPage.erreur(messageLabel, I18n.t("sv.restEchec", e.getMessage()));
        }
    }

    static boolean estSauvegardeValide(Path fichier) {
        if (!Files.isRegularFile(fichier)) {
            return false;
        }
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + fichier.toAbsolutePath());
             Statement st = c.createStatement()) {
            for (String table : TABLES_REQUISES) {
                try (ResultSet rs = st.executeQuery(
                        "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = '" + table + "'")) {
                    if (!rs.next() || rs.getInt(1) == 0) {
                        return false;
                    }
                }
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM admin")) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            return false;
        }
    }
}
