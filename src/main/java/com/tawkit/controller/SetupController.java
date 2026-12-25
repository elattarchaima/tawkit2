package com.tawkit.controller;

import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.SettingsDAO;
import com.tawkit.exception.ValidationException;
import com.tawkit.model.AppSettings;
import com.tawkit.model.Mosque;
import com.tawkit.util.I18n;
import com.tawkit.view.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Premier lancement : choix de la langue, mosquée et création du compte administrateur.
 * Même thème sombre que le panneau d'administration.
 */
public class SetupController extends JPanel {

    private final OutilsPage.Champ mosqueNameField = new OutilsPage.Champ(I18n.t("setup.04"), 20);
    private final javax.swing.JComboBox<Object> cityField = OutilsPage.listeVilles();
    private final OutilsPage.Champ reponseField = new OutilsPage.Champ(I18n.t("rc.reponse"), 20);
    private final OutilsPage.Champ usernameField = new OutilsPage.Champ(I18n.t("setup.07"), 20);
    private final OutilsPage.ChampMdp passwordField = new OutilsPage.ChampMdp(I18n.t("setup.08"), 20);
    private final OutilsPage.ChampMdp confirmField = new OutilsPage.ChampMdp(I18n.t("setup.09"), 20);
    private final JTextArea messageLabel = OutilsPage.message();
    private final MosqueDAO mosqueDAO = new MosqueDAO();

    /** Construit l'assistant : langue, mosquée, ville, compte administrateur, question secrète. */
    public SetupController() {
        super(new BorderLayout());
        setBackground(Theme.ADMIN_FOND);
        mosqueNameField.setName("mosqueNameField");
        reponseField.setName("reponseField");
        cityField.setName("cityField");
        usernameField.setName("usernameField");
        passwordField.setName("passwordField");
        confirmField.setName("confirmField");

        // ----- Barre du haut : marque + choix de la langue -----
        JPanel haut = new JPanel(new BorderLayout());
        haut.setBackground(Theme.ADMIN_BARRE);
        haut.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.ADMIN_BORD),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)));
        JLabel marque = new JLabel("TAWKIT DESKTOP");
        marque.setForeground(Theme.ADMIN_GRIS);
        marque.setFont(Theme.police(Font.BOLD, 12));
        JPanel langues = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        langues.setOpaque(false);
        langues.add(boutonLangue("العربية", "ar", "btnAr"));
        langues.add(boutonLangue("Français", "fr", "btnFr"));
        langues.add(boutonLangue("English", "en", "btnEn"));
        haut.add(marque, BorderLayout.LINE_START);
        haut.add(langues, BorderLayout.LINE_END);
        add(haut, BorderLayout.NORTH);

        // ----- Formulaire -----
        JPanel boite = new JPanel();
        boite.setOpaque(false);
        boite.setLayout(new BoxLayout(boite, BoxLayout.Y_AXIS));
        JLabel bienvenue = new JLabel(I18n.t("setup.01"));
        bienvenue.setFont(Theme.police(Font.BOLD, 24));
        bienvenue.setForeground(Theme.ADMIN_TEXTE);
        JLabel sousTitre = new JLabel(I18n.t("setup.02"));
        sousTitre.setFont(Theme.police(Font.PLAIN, 15));
        sousTitre.setForeground(Theme.ADMIN_OR);
        OutilsPage.Bouton terminer = OutilsPage.boutonOr(I18n.t("setup.10"), e -> onFinish());
        terminer.setName("btnTerminer");
        confirmField.addActionListener(e -> onFinish());
        ajouter(boite, bienvenue, 6);
        ajouter(boite, sousTitre, 18);
        ajouter(boite, section(I18n.t("setup.03")), 8);
        ajouter(boite, mosqueNameField, 8);
        ajouter(boite, OutilsPage.ligne(etiquette(I18n.t("setup.05")), cityField), 16);
        ajouter(boite, section(I18n.t("setup.06")), 8);
        ajouter(boite, usernameField, 8);
        ajouter(boite, OutilsPage.avecOeil(passwordField), 8);
        ajouter(boite, OutilsPage.avecOeil(confirmField), 16);
        ajouter(boite, section(I18n.t("rc.section")), 8);
        JLabel question = etiquette(OutilsPage.question());
        question.setName("questionLabel");
        ajouter(boite, question, 8);
        ajouter(boite, reponseField, 16);
        ajouter(boite, terminer, 10);
        ajouter(boite, messageLabel, 0);
        JPanel milieu = new JPanel(new GridBagLayout());
        milieu.setOpaque(false);
        milieu.add(boite);
        add(milieu, BorderLayout.CENTER);
        OutilsPage.orienter(this);
    }

    /** Petit texte au-dessus d'un champ. */
    private static JLabel etiquette(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.police(Font.PLAIN, 14));
        l.setForeground(Theme.ADMIN_GRIS);
        return l;
    }

    /** Titre d'une partie de l'assistant. */
    private static JLabel section(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.police(Font.BOLD, 14));
        l.setForeground(Theme.ADMIN_OR);
        return l;
    }

    /** Ajoute un élément à l'assistant, avec un espace en dessous. */
    private static void ajouter(JPanel boite, JComponent c, int espace) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        if (c instanceof javax.swing.JTextField || c instanceof OutilsPage.Bouton || c instanceof JTextArea
                || c instanceof JPanel || c instanceof javax.swing.JComboBox) {
            c.setMaximumSize(new Dimension(360, c instanceof JTextArea ? 80 : 40));
            c.setPreferredSize(new Dimension(360, c instanceof JTextArea ? 50 : 38));
        }
        boite.add(c);
        if (espace > 0) {
            boite.add(Box.createVerticalStrut(espace));
        }
    }

    /** Bouton de langue (العربية, Français, English) en haut de l'assistant. */
    private javax.swing.JButton boutonLangue(String texte, String code, String nom) {
        boolean choisi = code.equals(I18n.langue());
        OutilsPage.Bouton b = new OutilsPage.Bouton(texte,
                choisi ? new Color(0x8a6d12) : new Color(0x2b3035), choisi ? Color.WHITE : Theme.ADMIN_GRIS);
        b.setName(nom);
        b.setFont(Theme.police(Font.PLAIN, 13));
        b.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        b.addActionListener(e -> changerLangue(code));
        return b;
    }

    /** Choix de la langue dès le premier écran : l'assistant est rechargé dans cette langue. */
    private void changerLangue(String code) {
        try {
            SettingsDAO dao = new SettingsDAO();
            AppSettings reglages = dao.loadAppSettings();
            reglages.setLanguage(code);
            dao.saveAppSettings(reglages);
        } catch (RuntimeException e) {
            // la langue s'applique quand même pour cette session
        }
        I18n.setLangue(code);
        SwingUtilities.invokeLater(Navigation::afficherAssistant);
    }

    /** Bouton « Terminer » : vérifie les champs, crée l'admin, enregistre la question et la mosquée. */
    private void onFinish() {
        String erreur = verifierSaisie();                 // champs vides, mot de passe trop court, différents…
        if (erreur != null) {
            OutilsPage.erreur(messageLabel, erreur);
            return;
        }
        char[] mdp = passwordField.getPassword();
        try {
            Navigation.auth().createFirstAdmin(usernameField.getText(), mdp);   // admin avec sel + hash
            new com.tawkit.service.RecuperationService().definir(OutilsPage.question(),
                    reponseField.getText().toCharArray());                         // réponse secrète (hash)
            enregistrerMosquee();
            Navigation.afficherDisplay();                 // écran des fidèles…
            Navigation.afficherConnexion();               // …avec l'écran de connexion par-dessus
        } catch (ValidationException e) {
            OutilsPage.erreur(messageLabel, e.getMessage());
        } finally {
            Arrays.fill(mdp, ' ');                        // mot de passe effacé de la mémoire
            passwordField.setText("");
            confirmField.setText("");
        }
    }

    /** Enregistre le nom et la ville de la mosquée (table mosque). */
    private void enregistrerMosquee() {
        Mosque mosque = mosqueDAO.find();
        if (mosque != null) {
            mosque.setName(mosqueNameField.getText().trim());
            mosque.setCity(OutilsPage.ville(cityField));
            mosqueDAO.update(mosque);
        }
    }

    /** Vérifie les champs ; renvoie le message d'erreur à afficher, ou null si tout est bon. */
    private String verifierSaisie() {
        String nom = mosqueNameField.getText().trim();
        String ville = OutilsPage.ville(cityField);
        String identifiant = usernameField.getText().trim();
        char[] mdp = passwordField.getPassword();
        char[] confirmation = confirmField.getPassword();
        try {
            if (nom.length() < 2) {
                return I18n.t("st.nom");
            }
            if (ville.isEmpty()) {
                return I18n.t("st.ville");
            }
            if (identifiant.length() < 3 || identifiant.length() > 30) {
                return I18n.t("st.identifiant");
            }
            if (mdp.length < 8) {
                return I18n.t("st.mdpCourt");
            }
            if (!Arrays.equals(mdp, confirmation)) {
                return I18n.t("st.mdpDifferents");
            }
            if (reponseField.getText().replaceAll("[^\\p{L}\\p{N}]", "").length() < 2) {
                return I18n.t("rc.reponseCourte");
            }
            return null;
        } finally {
            Arrays.fill(mdp, ' ');
            Arrays.fill(confirmation, ' ');
        }
    }
}
