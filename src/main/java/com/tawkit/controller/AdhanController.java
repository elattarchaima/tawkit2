package com.tawkit.controller;

import com.tawkit.dao.OptionsDAO;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.util.I18n;
import java.awt.GridLayout;
import java.time.LocalTime;
import java.util.regex.Pattern;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;

/** Page « Adhan et iqama » : corrections rapides, iqama par prière, Joumou'a. */
public class AdhanController extends OutilsPage.Colonne {

    private static final Pattern FORMAT_HEURE = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final String[] CLES = {"FAJR", "DOHR", "ASR", "MAGHRIB", "ICHA"};

    private final JCheckBox heureEteCheck = OutilsPage.caseACocher(I18n.t("adhan.03"));
    private final JCheckBox ichaRamadanCheck = OutilsPage.caseACocher(I18n.t("adhan.04"));
    private final JCheckBox afficherIqamaCheck = OutilsPage.caseACocher(I18n.t("adhan.06"));
    private final OutilsPage.Champ joumouaField = new OutilsPage.Champ("HH:MM", 6);
    private final JTextArea messageLabel = OutilsPage.message();
    private final OptionsDAO optionsDAO = new OptionsDAO();
    private final JSpinner[] iqama = new JSpinner[5];
    private final JSpinner[] corrections = new JSpinner[5];
    private final JSpinner correctionChourouk;

    public AdhanController() {
        super(12);
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        heureEteCheck.setSelected(o.isHeureEte());
        ichaRamadanCheck.setSelected(o.isIchaRamadan());
        afficherIqamaCheck.setSelected(o.isAfficherIqama());
        joumouaField.setText(o.getHeureJoumoua() == null ? "" : o.getHeureJoumoua().toString());
        joumouaField.setName("joumouaField");

        ajouter(OutilsPage.titre(I18n.t("adhan.01")));
        ajouter(OutilsPage.note(I18n.t("adhan.02")));
        ajouter(heureEteCheck);
        ajouter(ichaRamadanCheck);
        ajouter(OutilsPage.separateur());
        ajouter(OutilsPage.titre(I18n.t("adhan.05")));
        ajouter(afficherIqamaCheck);
        JPanel grille = new JPanel(new GridLayout(7, 3, 14, 8));
        grille.setOpaque(false);
        grille.add(OutilsPage.texte(I18n.t("ad.colPriere")));
        grille.add(OutilsPage.texte(I18n.t("ad.colIqama")));
        grille.add(OutilsPage.texte(I18n.t("ad.colAjustement")));
        for (int i = 0; i < 5; i++) {
            iqama[i] = OutilsPage.spinner(0, 60, o.getIqama(i));
            corrections[i] = OutilsPage.spinner(-60, 60, o.getCorrection(i));
            grille.add(OutilsPage.texte(I18n.t("priere." + CLES[i])));
            grille.add(OutilsPage.ligne(iqama[i]));
            grille.add(OutilsPage.ligne(corrections[i]));
        }
        correctionChourouk = OutilsPage.spinner(-60, 60, o.getCorrectionChourouk());
        grille.add(OutilsPage.texte(I18n.t("priere.CHOUROUK")));
        grille.add(OutilsPage.texte("—"));
        grille.add(OutilsPage.ligne(correctionChourouk));
        OutilsPage.orienter(grille);
        ajouter(grille);
        ajouter(OutilsPage.separateur());
        ajouter(OutilsPage.titre(I18n.t("adhan.07")));
        ajouter(OutilsPage.ligne(OutilsPage.texte(I18n.t("adhan.08")), joumouaField));
        ajouter(OutilsPage.ligne(OutilsPage.boutonVert(I18n.t("adhan.10"), e -> onEnregistrer())));
        ajouter(messageLabel);
    }

    private void onEnregistrer() {
        String joumoua = joumouaField.getText().trim();
        if (!joumoua.isEmpty() && !FORMAT_HEURE.matcher(joumoua).matches()) {
            OutilsPage.erreur(messageLabel, I18n.t("ad.joumoua"));
            return;
        }
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        o.setHeureEte(heureEteCheck.isSelected());
        o.setIchaRamadan(ichaRamadanCheck.isSelected());
        o.setAfficherIqama(afficherIqamaCheck.isSelected());
        for (int i = 0; i < 5; i++) {
            o.setIqama(i, OutilsPage.valeur(iqama[i]));
            o.setCorrection(i, OutilsPage.valeur(corrections[i]));
        }
        o.setCorrectionChourouk(OutilsPage.valeur(correctionChourouk));
        o.setHeureJoumoua(joumoua.isEmpty() ? null : LocalTime.parse(joumoua));
        optionsDAO.enregistrer(o.versMap());
        OutilsPage.succes(messageLabel, I18n.t("ad.ok"));
    }
}
