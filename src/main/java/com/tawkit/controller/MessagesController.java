package com.tawkit.controller;

import com.tawkit.dao.MessageDAO;
import com.tawkit.dao.OptionsDAO;
import com.tawkit.dao.SettingsDAO;
import com.tawkit.exception.ValidationException;
import com.tawkit.model.DisplaySettings;
import com.tawkit.model.Message;
import com.tawkit.model.MessageType;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.util.I18n;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;

/** Page « Annonces, messages et adhkar ». */
public class MessagesController extends OutilsPage.Colonne {

    private static final int TEXTE_MAX = 500;
    private static final int DUREE_MIN = 5;
    private static final int DUREE_MAX = 120;
    private static final MessageType[] ORDRE_TYPES = {MessageType.VERSE, MessageType.HADITH,
            MessageType.INVOCATION, MessageType.ANNOUNCEMENT, MessageType.DHIKR};

    private final Tableau<Message> table;
    private final JComboBox<String> typeCombo = new JComboBox<>();
    private final JTextArea texteArea = new JTextArea(3, 40);
    private final OutilsPage.Champ sourceField = new OutilsPage.Champ(I18n.t("messages.07"), 30);
    private final JCheckBox actifCheck = OutilsPage.caseACocher(I18n.t("messages.08"));
    private final JTextArea messageLabel = OutilsPage.message();
    private final JSpinner dureeSpinner = OutilsPage.spinner(DUREE_MIN, DUREE_MAX, 15);
    private final JCheckBox bandeauCheck = OutilsPage.caseACocher(I18n.t("messages.16"));

    private final OptionsDAO optionsDAO = new OptionsDAO();
    private final MessageDAO messageDAO = new MessageDAO();
    private final SettingsDAO settingsDAO = new SettingsDAO();

    public MessagesController() {
        super(12);
        table = new Tableau<>(I18n.t("m.vide"),
                new String[] {I18n.t("messages.01"), I18n.t("messages.02"), I18n.t("messages.03"), I18n.t("messages.04")},
                new int[] {110, 420, 170, 70},
                m -> libelleType(m.getType()), m -> texte(m.getText()), m -> texte(m.getSource()),
                m -> m.isActive() ? I18n.t("m.oui") : I18n.t("m.non"));
        table.quandSelection(this::remplirFormulaire);
        for (MessageType t : ORDRE_TYPES) {
            typeCombo.addItem(libelleType(t));
        }
        typeCombo.setSelectedItem(libelleType(MessageType.VERSE));
        typeCombo.setName("typeCombo");
        texteArea.setName("texteArea");
        sourceField.setName("sourceField");
        texteArea.setLineWrap(true);
        texteArea.setWrapStyleWord(true);
        OutilsPage.orienter(texteArea);
        actifCheck.setSelected(true);

        ajouter(table, true);
        ajouter(OutilsPage.titre(I18n.t("messages.05")));
        JPanel grille = new JPanel(new GridBagLayout());
        grille.setOpaque(false);
        ajouterCase(grille, OutilsPage.texte(I18n.t("messages.01")), 0, 0, false);
        ajouterCase(grille, OutilsPage.ligne(typeCombo), 1, 0, true);
        ajouterCase(grille, OutilsPage.texte(I18n.t("messages.02")), 0, 1, false);
        JScrollPane zone = new JScrollPane(texteArea);
        zone.setPreferredSize(new java.awt.Dimension(500, 80));
        ajouterCase(grille, zone, 1, 1, true);
        ajouterCase(grille, OutilsPage.texte(I18n.t("messages.03")), 0, 2, false);
        ajouterCase(grille, sourceField, 1, 2, true);
        ajouterCase(grille, actifCheck, 1, 3, true);
        OutilsPage.orienter(grille);
        ajouter(grille);
        JButton enregistrer = OutilsPage.boutonVert(I18n.t("messages.10"), e -> onEnregistrer());
        enregistrer.setName("btnEnregistrer");
        ajouter(OutilsPage.ligne(OutilsPage.bouton(I18n.t("messages.09"), e -> onNouveau()), enregistrer,
                OutilsPage.bouton(I18n.t("messages.11"), e -> onBasculer()),
                OutilsPage.boutonRouge(I18n.t("messages.12"), e -> onSupprimer())));
        ajouter(messageLabel);
        ajouter(OutilsPage.separateur());
        ajouter(OutilsPage.ligne(OutilsPage.texte(I18n.t("messages.13")), dureeSpinner,
                OutilsPage.texte(I18n.t("messages.14")),
                OutilsPage.bouton(I18n.t("messages.15"), e -> onEnregistrerDuree())));
        bandeauCheck.setName("bandeauCheck");
        bandeauCheck.addActionListener(e -> onBandeau());
        ajouter(bandeauCheck);
        ajouter(OutilsPage.note(I18n.t("messages.17")));

        chargerMessages();
        DisplaySettings reglages = settingsDAO.loadDisplaySettings();
        dureeSpinner.setValue(Math.max(DUREE_MIN, Math.min(DUREE_MAX, reglages.getMessageDuration())));
        bandeauCheck.setSelected(OptionsTawkit.depuis(optionsDAO.lireTout()).isBandeauDefilant());
    }

    private static void ajouterCase(JPanel grille, JComponent c, int x, int y, boolean large) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x;
        g.gridy = y;
        g.insets = new Insets(3, 0, 3, 10);
        g.anchor = GridBagConstraints.LINE_START;
        g.fill = large ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE;
        g.weightx = large ? 1 : 0;
        grille.add(c, g);
    }

    private void onBandeau() {
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        o.setBandeauDefilant(bandeauCheck.isSelected());
        optionsDAO.enregistrer(o.versMap());
        OutilsPage.succes(messageLabel, bandeauCheck.isSelected() ? I18n.t("m.bandeauOn") : I18n.t("m.bandeauOff"));
    }

    private void chargerMessages() {
        table.remplir(messageDAO.findAll());
    }

    private void onNouveau() {
        viderFormulaire();
        messageLabel.setText("");
    }

    private void onEnregistrer() {
        try {
            valider();
            MessageType type = typeDepuisLibelle((String) typeCombo.getSelectedItem());
            String texte = texteArea.getText().trim();
            String source = sourceField.getText().trim();
            boolean actif = actifCheck.isSelected();
            Message choisi = table.selection();
            if (choisi == null) {
                Message nouveau = new Message(type, texte, source, actif);
                messageDAO.save(nouveau);
                if (nouveau.getId() == 0) {
                    OutilsPage.erreur(messageLabel, I18n.t("m.echec"));
                    return;
                }
                chargerMessages();
                viderFormulaire();
                OutilsPage.succes(messageLabel, I18n.t("m.ajoute"));
            } else {
                choisi.setType(type);
                choisi.setText(texte);
                choisi.setSource(source);
                choisi.setActive(actif);
                messageDAO.update(choisi);
                chargerMessages();
                viderFormulaire();
                OutilsPage.succes(messageLabel, I18n.t("m.modifie"));
            }
        } catch (ValidationException e) {
            OutilsPage.erreur(messageLabel, e.getMessage());
        }
    }

    private void onBasculer() {
        Message choisi = table.selection();
        if (choisi == null) {
            OutilsPage.erreur(messageLabel, I18n.t("m.selection"));
            return;
        }
        if (choisi.isActive()) {
            choisi.deactivate();
        } else {
            choisi.activate();
        }
        messageDAO.update(choisi);
        boolean actif = choisi.isActive();
        chargerMessages();
        viderFormulaire();
        OutilsPage.succes(messageLabel, actif ? I18n.t("m.active") : I18n.t("m.desactive"));
    }

    private void onSupprimer() {
        Message choisi = table.selection();
        if (choisi == null) {
            OutilsPage.erreur(messageLabel, I18n.t("m.selection"));
            return;
        }
        if (OutilsPage.confirmer(this, I18n.t("m.confirmer"))) {
            messageDAO.delete(choisi.getId());
            chargerMessages();
            viderFormulaire();
            OutilsPage.succes(messageLabel, I18n.t("m.supprime"));
        }
    }

    private void onEnregistrerDuree() {
        int duree;
        try {
            duree = Integer.parseInt(((JSpinner.DefaultEditor) dureeSpinner.getEditor()).getTextField().getText().trim());
        } catch (NumberFormatException e) {
            OutilsPage.erreur(messageLabel, I18n.t("m.dureeEntier", DUREE_MIN, DUREE_MAX));
            return;
        }
        if (duree < DUREE_MIN || duree > DUREE_MAX) {
            OutilsPage.erreur(messageLabel, I18n.t("m.dureeBornes", DUREE_MIN, DUREE_MAX));
            return;
        }
        dureeSpinner.setValue(duree);
        DisplaySettings reglages = settingsDAO.loadDisplaySettings();
        reglages.setMessageDuration(duree);
        settingsDAO.saveDisplaySettings(reglages);
        OutilsPage.succes(messageLabel, I18n.t("m.dureeOk", duree));
    }

    private void valider() throws ValidationException {
        String type = (String) typeCombo.getSelectedItem();
        String texte = texteArea.getText().trim();
        String source = sourceField.getText().trim();
        if (type == null) {
            throw new ValidationException(I18n.t("m.type"));
        }
        if (texte.isEmpty()) {
            throw new ValidationException(I18n.t("m.texte"));
        }
        if (texte.length() > TEXTE_MAX) {
            throw new ValidationException(I18n.t("m.tropLong", TEXTE_MAX, texte.length()));
        }
        MessageType mt = typeDepuisLibelle(type);
        if ((mt == MessageType.VERSE || mt == MessageType.HADITH || mt == MessageType.DHIKR) && source.isEmpty()) {
            throw new ValidationException(I18n.t("m.source"));
        }
    }

    private void remplirFormulaire(Message m) {
        typeCombo.setSelectedItem(libelleType(m.getType()));
        texteArea.setText(texte(m.getText()));
        sourceField.setText(texte(m.getSource()));
        actifCheck.setSelected(m.isActive());
        messageLabel.setText("");
    }

    private void viderFormulaire() {
        table.viderSelection();
        typeCombo.setSelectedItem(libelleType(MessageType.VERSE));
        texteArea.setText("");
        sourceField.setText("");
        actifCheck.setSelected(true);
    }

    private static String libelleType(MessageType type) {
        MessageType t = type == null ? MessageType.ANNOUNCEMENT : type;
        return t == MessageType.DHIKR ? I18n.t("m.typeDhikr") : I18n.t("type." + t.name());
    }

    private static MessageType typeDepuisLibelle(String libelle) {
        for (MessageType t : ORDRE_TYPES) {
            if (libelleType(t).equals(libelle)) {
                return t;
            }
        }
        return MessageType.ANNOUNCEMENT;
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }
}
