package com.tawkit.controller;

import com.tawkit.dao.SettingsDAO;
import com.tawkit.model.AppSettings;
import com.tawkit.util.I18n;
import com.tawkit.view.Theme;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Rubrique « Langue » : العربية, Français ou English.
 * Le choix est enregistré (app_settings.language) et s'applique tout de suite
 * à l'écran des fidèles et au panneau d'administration.
 */
public class LangueController extends OutilsPage.Colonne {

    private final SettingsDAO settingsDAO = new SettingsDAO();
    private final JTextArea messageLabel = OutilsPage.message();

    public LangueController() {
        super(14);
        ajouter(OutilsPage.note(I18n.t("langue.01")));
        ajouter(bouton("العربية", "ar", "btnAr"));
        ajouter(bouton("Français", "fr", "btnFr"));
        ajouter(bouton("English", "en", "btnEn"));
        ajouter(messageLabel);
    }

    private OutilsPage.Bouton bouton(String texte, String code, String nom) {
        boolean choisi = code.equals(I18n.langue());
        OutilsPage.Bouton b = new OutilsPage.Bouton(texte, choisi ? new Color(0x8a6d12) : new Color(0x2b3035),
                Color.WHITE);
        b.setName(nom);
        b.setFont(Theme.police(Font.PLAIN, 20));
        b.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        b.setPreferredSize(new Dimension(560, 56));
        b.addActionListener(e -> choisir(code));
        return b;
    }

    private void choisir(String code) {
        if (code.equals(I18n.langue())) {
            return;
        }
        try {
            AppSettings reglages = settingsDAO.loadAppSettings();
            reglages.setLanguage(code);
            settingsDAO.saveAppSettings(reglages);
        } catch (RuntimeException e) {
            OutilsPage.erreur(messageLabel, e.getMessage());
            return;
        }
        // Après la fin du clic : l'écran et le panneau sont reconstruits dans la nouvelle langue
        SwingUtilities.invokeLater(() -> Navigation.changerLangue(code));
    }
}
