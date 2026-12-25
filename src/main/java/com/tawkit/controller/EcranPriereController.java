package com.tawkit.controller;

import com.tawkit.dao.OptionsDAO;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.model.OptionsTawkit.ModePriere;
import com.tawkit.util.I18n;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTextArea;

/** Page « Écran pendant la prière » : invocation, écran noir ou rien ; adhkar après la prière. */
public class EcranPriereController extends OutilsPage.Colonne {

    private static final String[] CLES = {"FAJR", "DOHR", "ASR", "MAGHRIB", "ICHA"};

    private final JRadioButton modeInvocation = OutilsPage.choix(I18n.t("ecranpriere.02"));
    private final JRadioButton modeNoir = OutilsPage.choix(I18n.t("ecranpriere.03"));
    private final JRadioButton modeAucun = OutilsPage.choix(I18n.t("ecranpriere.05"));
    private final JCheckBox horlogeCheck = OutilsPage.caseACocher(I18n.t("ecranpriere.04"));
    private final JCheckBox adhkarCheck = OutilsPage.caseACocher(I18n.t("ecranpriere.08"));
    private final JSpinner dureeAdhkarSpinner;
    private final JTextArea messageLabel = OutilsPage.message();
    private final OptionsDAO optionsDAO = new OptionsDAO();
    private final JSpinner[] durees = new JSpinner[5];

    public EcranPriereController() {
        super(12);
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        ButtonGroup groupe = new ButtonGroup();
        groupe.add(modeInvocation);
        groupe.add(modeNoir);
        groupe.add(modeAucun);
        switch (o.getModePriere()) {
            case ECRAN_NOIR -> modeNoir.setSelected(true);
            case AUCUN -> modeAucun.setSelected(true);
            default -> modeInvocation.setSelected(true);
        }
        horlogeCheck.setSelected(o.isHorlogeEcranNoir());
        horlogeCheck.setBorder(BorderFactory.createEmptyBorder(0, 26, 0, 26));
        Runnable majHorloge = () -> horlogeCheck.setEnabled(modeNoir.isSelected());
        modeInvocation.addActionListener(e -> majHorloge.run());
        modeNoir.addActionListener(e -> majHorloge.run());
        modeAucun.addActionListener(e -> majHorloge.run());
        majHorloge.run();

        ajouter(OutilsPage.titre(I18n.t("ecranpriere.01")));
        ajouter(modeInvocation);
        ajouter(modeNoir);
        ajouter(horlogeCheck);
        ajouter(modeAucun);
        ajouter(OutilsPage.titre(I18n.t("ecranpriere.06")));
        JPanel grille = new JPanel(new GridLayout(5, 2, 14, 8));
        grille.setOpaque(false);
        for (int i = 0; i < 5; i++) {
            durees[i] = OutilsPage.spinner(1, 60, o.getDureePriere(i));
            grille.add(OutilsPage.texte(I18n.t("priere." + CLES[i])));
            grille.add(OutilsPage.ligne(durees[i]));
        }
        OutilsPage.orienter(grille);
        ajouter(grille);
        ajouter(OutilsPage.separateur());
        ajouter(OutilsPage.titre(I18n.t("ecranpriere.07")));
        adhkarCheck.setSelected(o.isAdhkarActifs());
        dureeAdhkarSpinner = OutilsPage.spinner(1, 30, o.getDureeAdhkar());
        adhkarCheck.addActionListener(e -> dureeAdhkarSpinner.setEnabled(adhkarCheck.isSelected()));
        dureeAdhkarSpinner.setEnabled(adhkarCheck.isSelected());
        ajouter(adhkarCheck);
        ajouter(OutilsPage.ligne(OutilsPage.texte(I18n.t("ecranpriere.09")), dureeAdhkarSpinner,
                OutilsPage.texte(I18n.t("ecranpriere.10"))));
        ajouter(OutilsPage.ligne(OutilsPage.boutonVert(I18n.t("ecranpriere.12"), e -> onEnregistrer())));
        ajouter(messageLabel);
    }

    private void onEnregistrer() {
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        o.setModePriere(modeNoir.isSelected() ? ModePriere.ECRAN_NOIR
                : modeAucun.isSelected() ? ModePriere.AUCUN : ModePriere.INVOCATION);
        o.setHorlogeEcranNoir(horlogeCheck.isSelected());
        for (int i = 0; i < 5; i++) {
            o.setDureePriere(i, OutilsPage.valeur(durees[i]));
        }
        o.setAdhkarActifs(adhkarCheck.isSelected());
        o.setDureeAdhkar(OutilsPage.valeur(dureeAdhkarSpinner));
        optionsDAO.enregistrer(o.versMap());
        OutilsPage.succes(messageLabel, I18n.t("ep.ok"));
    }
}
