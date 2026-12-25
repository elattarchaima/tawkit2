package com.tawkit.controller;

import com.tawkit.dao.SettingsDAO;
import com.tawkit.exception.AuthenticationException;
import com.tawkit.exception.ValidationException;
import com.tawkit.model.AppSettings;
import com.tawkit.util.I18n;
import java.awt.Dimension;
import java.util.Arrays;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;

/** Page « Paramètres et mot de passe ». */
public class ParametresController extends OutilsPage.Colonne {

    private final String libelle24h = I18n.t("p.24h");
    private final String libelle12h = I18n.t("p.12h");
    private final JComboBox<String> formatCombo = new JComboBox<>(new String[] {libelle24h, libelle12h});
    private final JSpinner hijriSpinner = OutilsPage.spinner(-2, 2, 0);
    private final JTextArea affichageMessage = OutilsPage.message();
    private final OutilsPage.ChampMdp ancienField = new OutilsPage.ChampMdp(I18n.t("parametres.08"), 24);
    private final OutilsPage.ChampMdp nouveauField = new OutilsPage.ChampMdp(I18n.t("parametres.09"), 24);
    private final OutilsPage.ChampMdp confirmField = new OutilsPage.ChampMdp(I18n.t("parametres.10"), 24);
    private final JTextArea motDePasseMessage = OutilsPage.message();
    private final SettingsDAO settingsDAO = new SettingsDAO();
    private final com.tawkit.service.RecuperationService recuperation = new com.tawkit.service.RecuperationService();
    private final OutilsPage.Champ reponseField = new OutilsPage.Champ(I18n.t("rc.reponse"), 24);
    private final JTextArea questionMessage = OutilsPage.message();

    /** Page « Paramètres et mot de passe » : affichage, mot de passe, question secrète. */
    public ParametresController() {
        super(12);
        ancienField.setName("ancienField");
        nouveauField.setName("nouveauField");
        confirmField.setName("confirmField");
        motDePasseMessage.setName("motDePasseMessage");
        questionMessage.setName("questionMessage");
        reponseField.setName("reponseField");
        AppSettings reglages = settingsDAO.loadAppSettings();
        formatCombo.setSelectedItem("12h".equals(reglages.getTimeFormat()) ? libelle12h : libelle24h);
        hijriSpinner.setValue(Math.max(-2, Math.min(2, reglages.getHijriOffset())));

        ajouter(OutilsPage.titre(I18n.t("parametres.01")));
        ajouter(OutilsPage.ligne(etiquette("parametres.02"), formatCombo));
        ajouter(OutilsPage.ligne(etiquette("parametres.03"), hijriSpinner, OutilsPage.texte(I18n.t("parametres.04"))));
        ajouter(OutilsPage.note(I18n.t("parametres.05")));
        ajouter(OutilsPage.ligne(OutilsPage.boutonVert(I18n.t("parametres.06"), e -> onEnregistrerAffichage())));
        ajouter(affichageMessage);
        ajouter(OutilsPage.separateur());
        ajouter(OutilsPage.titre(I18n.t("parametres.07")));
        ajouter(OutilsPage.avecOeil(ancienField));
        ajouter(OutilsPage.avecOeil(nouveauField));
        ajouter(OutilsPage.avecOeil(confirmField));
        javax.swing.JButton changer = OutilsPage.boutonVert(I18n.t("parametres.07"), e -> onChangerMotDePasse());
        changer.setName("btnChangerMotDePasse");
        ajouter(OutilsPage.ligne(changer));
        ajouter(motDePasseMessage);

        // Question secrète (pour « Mot de passe oublié ? » dans la connexion)
        ajouter(OutilsPage.separateur());
        ajouter(OutilsPage.titre(I18n.t("rc.section")));
        javax.swing.JLabel question = OutilsPage.texte(OutilsPage.question());
        question.setName("questionLabel");
        ajouter(question);
        ajouter(reponseField);
        javax.swing.JButton enregistrerQuestion = OutilsPage.boutonVert(I18n.t("rc.enregistrer"), e -> onQuestion());
        enregistrerQuestion.setName("btnEnregistrerQuestion");
        ajouter(OutilsPage.ligne(enregistrerQuestion));
        ajouter(questionMessage);
    }

    /** Bouton « Enregistrer » de la question secrète : enregistre le hash de la nouvelle réponse. */
    private void onQuestion() {
        try {
            recuperation.definir(OutilsPage.question(), reponseField.getText().toCharArray());
            reponseField.setText("");
            OutilsPage.succes(questionMessage, I18n.t("rc.enregistree"));
        } catch (ValidationException e) {
            OutilsPage.erreur(questionMessage, e.getMessage());
        }
    }

    /** Texte à gauche d'un champ, de largeur fixe pour aligner les champs. */
    private static JLabel etiquette(String cle) {
        JLabel l = OutilsPage.texte(I18n.t(cle));
        l.setPreferredSize(new Dimension(220, l.getPreferredSize().height));
        return l;
    }

    /** Enregistre le format de l'heure (12 h / 24 h) et le décalage de la date hégirienne. */
    private void onEnregistrerAffichage() {
        AppSettings reglages = settingsDAO.loadAppSettings();
        reglages.setTimeFormat(libelle12h.equals(formatCombo.getSelectedItem()) ? "12h" : "24h");
        int decalage = OutilsPage.valeur(hijriSpinner);
        reglages.setHijriOffset(decalage);
        settingsDAO.saveAppSettings(reglages);
        OutilsPage.succes(affichageMessage, I18n.t("p.enregistre", formatCombo.getSelectedItem(),
                (decalage > 0 ? "+" : "") + decalage));
    }

    /** Bouton « Changer le mot de passe » : vérifie l'ancien, puis enregistre le nouveau (sel + hash). */
    private void onChangerMotDePasse() {
        char[] ancien = ancienField.getPassword();
        char[] nouveau = nouveauField.getPassword();
        char[] confirmation = confirmField.getPassword();
        try {
            valider(ancien, nouveau, confirmation);
            Navigation.auth().changePassword(ancien, nouveau);
            OutilsPage.succes(motDePasseMessage, I18n.t("p.mdpModifie"));
        } catch (ValidationException | AuthenticationException e) {
            OutilsPage.erreur(motDePasseMessage, e.getMessage());
        } finally {
            Arrays.fill(ancien, ' ');
            Arrays.fill(nouveau, ' ');
            Arrays.fill(confirmation, ' ');
            ancienField.setText("");
            nouveauField.setText("");
            confirmField.setText("");
        }
    }

    /** Vérifie les trois champs avant de toucher à la base. */
    private void valider(char[] ancien, char[] nouveau, char[] confirmation) throws ValidationException {
        if (ancien.length == 0) {
            throw new ValidationException(I18n.t("p.mdpActuel"));
        }
        if (nouveau.length < 8) {
            throw new ValidationException(I18n.t("p.mdpCourt"));
        }
        if (!Arrays.equals(nouveau, confirmation)) {
            throw new ValidationException(I18n.t("p.mdpDifferents"));
        }
        if (Arrays.equals(ancien, nouveau)) {
            throw new ValidationException(I18n.t("p.mdpIdentique"));
        }
    }
}
