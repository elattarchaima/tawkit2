package com.tawkit.controller;

import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.SettingsDAO;
import com.tawkit.exception.ValidationException;
import com.tawkit.model.DisplaySettings;
import com.tawkit.model.Mosque;
import com.tawkit.service.VilleService;
import com.tawkit.util.I18n;
import com.tawkit.util.Villes;
import com.tawkit.service.VilleService;
import java.beans.PropertyChangeListener;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;

/** Page « Informations de la mosquée ». */
public class MosqueeController extends OutilsPage.Colonne {

    private final OutilsPage.Champ nomField = new OutilsPage.Champ(I18n.t("mosquee.03"), 30);
    private final javax.swing.JComboBox<Object> villeField = OutilsPage.listeVilles();
    private final OutilsPage.Champ adresseField = new OutilsPage.Champ(I18n.t("mosquee.07"), 30);
    private final OutilsPage.Champ paysField = new OutilsPage.Champ(I18n.t("mosquee.07"), 30);
    private final JCheckBox afficherNomCheck = OutilsPage.caseACocher(I18n.t("mosquee.10"));
    private final JTextArea messageLabel = OutilsPage.message();
    private final MosqueDAO mosqueDAO = new MosqueDAO();
    private final SettingsDAO settingsDAO = new SettingsDAO();
    private Mosque mosque;
    private final PropertyChangeListener villeSynchronisee = evenement -> {
        if (VilleService.PROPRIETE_VILLE.equals(evenement.getPropertyName())
                || VilleService.PROPRIETE_VILLES.equals(evenement.getPropertyName())) {
            rafraichirVille();
        }
    };

    public MosqueeController() {
        super(8);
        VilleService.ajouterEcouteur(villeSynchronisee);
        nomField.setName("nomField");
        villeField.setName("villeField");
        ajouter(OutilsPage.titre(I18n.t("mosquee.01")));
        ajouter(OutilsPage.texte(I18n.t("mosquee.02")));
        ajouter(nomField);
        ajouter(OutilsPage.texte(I18n.t("mosquee.04")));
        ajouter(OutilsPage.ligne(villeField));
        ajouter(OutilsPage.texte(I18n.t("mosquee.06")));
        ajouter(adresseField);
        ajouter(OutilsPage.texte(I18n.t("mosquee.08")));
        ajouter(paysField);
        ajouter(OutilsPage.separateur());
        ajouter(OutilsPage.titre(I18n.t("mosquee.09")));
        ajouter(afficherNomCheck);
        javax.swing.JButton enregistrer = OutilsPage.boutonVert(I18n.t("mosquee.11"), e -> onEnregistrer());
        enregistrer.setName("btnEnregistrer");
        ajouter(OutilsPage.ligne(enregistrer));
        ajouter(messageLabel);
        JLabel obligatoire = OutilsPage.texte(I18n.t("mosquee.12"));
        obligatoire.setForeground(com.tawkit.view.Theme.ADMIN_GRIS);
        ajouter(obligatoire);

        mosque = mosqueDAO.find();
        if (mosque == null) {
            OutilsPage.erreur(messageLabel, I18n.t("mq.lecture"));
            return;
        }
        nomField.setText(texte(mosque.getName()));
        OutilsPage.choisirVille(villeField, texte(mosque.getCity()));
        adresseField.setText(texte(mosque.getAddress()));
        paysField.setText(texte(mosque.getCountry()));
        afficherNomCheck.setSelected(settingsDAO.loadDisplaySettings().isShowMosqueName());
    }

    private void onEnregistrer() {
        if (mosque == null) {
            OutilsPage.erreur(messageLabel, I18n.t("mq.introuvable"));
            return;
        }
        try {
            valider();
            String ancienneVille = mosque.getCity() == null ? "" : mosque.getCity().trim();
            String nouvelleVille = OutilsPage.ville(villeField);
            mosque.setName(nomField.getText().trim());
            mosque.setCity(nouvelleVille);
            mosque.setAddress(adresseField.getText().trim());
            mosque.setCountry(paysField.getText().trim());
            mosqueDAO.update(mosque);
            DisplaySettings reglages = settingsDAO.loadDisplaySettings();
            reglages.setShowMosqueName(afficherNomCheck.isSelected());
            settingsDAO.saveDisplaySettings(reglages);
            if (!nouvelleVille.equalsIgnoreCase(ancienneVille)) {
                suivreVille(nouvelleVille);
            }
            OutilsPage.succes(messageLabel, I18n.t("mq.ok"));
        } catch (ValidationException e) {
            OutilsPage.erreur(messageLabel, e.getMessage());
        }
    }

    /**
     * La ville de la mosquée a changé : le calcul automatique suit la nouvelle ville
     * et les horaires calculés sont refaits tout de suite (les jours saisis à la main restent).
     */
    private void suivreVille(String ville) {
        Villes.Ville v = VilleService.changerVille(ville, true);
        if (v == null) {
            return;
        }
        Navigation.rafraichirDisplay();
        // Puis les horaires de l'API pour la nouvelle ville, si Internet marche
        com.tawkit.service.HorairesInternet.actualiserEnArrierePlan(62, n -> Navigation.rafraichirDisplay());
    }

    private void rafraichirVille() {
        String selection = OutilsPage.ville(villeField);
        if (selection.isBlank()) {
            selection = VilleService.villeActuelle();
        }
        villeField.removeAllItems();
        villeField.addItem("");
        for (Villes.Ville ville : Villes.toutes()) {
            villeField.addItem(ville);
        }
        OutilsPage.choisirVille(villeField, selection);
    }

    private void valider() throws ValidationException {
        String nom = nomField.getText().trim();
        if (nom.length() < 2 || nom.length() > 100) {
            throw new ValidationException(I18n.t("mq.nom"));
        }
        if (OutilsPage.ville(villeField).isEmpty()) {
            throw new ValidationException(I18n.t("mq.ville"));
        }
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }
}
