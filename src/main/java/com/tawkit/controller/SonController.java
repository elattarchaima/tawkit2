package com.tawkit.controller;

import com.tawkit.dao.OptionsDAO;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.util.I18n;
import com.tawkit.util.Son;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Page « Son de l'adhan » : l'adhan (MP3 ou WAV) joué à l'heure de chaque prière,
 * un adhan différent pour le Fajr si on veut, le volume, et les prières concernées.
 */
public class SonController extends OutilsPage.Colonne {

    private static final long TAILLE_MAX = 20L * 1024 * 1024;
    private static final Path DOSSIER_SONS = Path.of(System.getProperty("user.home"), ".tawkit", "sons");
    private static final String[] CLES = {"FAJR", "DOHR", "ASR", "MAGHRIB", "ICHA"};

    private final JCheckBox actifCheck = OutilsPage.caseACocher(I18n.t("sa.actif"));
    private final JCheckBox[] prieres = new JCheckBox[5];
    private final Fichier general = new Fichier("general");
    private final Fichier fajr = new Fichier("fajr");
    private final JSlider volume = new JSlider(0, 100, 80);
    private final JLabel volumeTexte = OutilsPage.texte("80 %");
    private final JTextArea messageLabel = OutilsPage.message();
    private final OptionsDAO optionsDAO = new OptionsDAO();
    private Son ecoute;

    public SonController() {
        super(12);
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        actifCheck.setName("adhanActifCheck");
        actifCheck.setSelected(o.isSonActif());
        general.chemin = o.getFichierSon();
        fajr.chemin = o.getFichierSonFajr();
        volume.setValue(o.getVolume());
        volume.setOpaque(false);
        volume.setPreferredSize(new java.awt.Dimension(260, 30));
        volume.addChangeListener(e -> {
            volumeTexte.setText(volume.getValue() + " %");
            if (ecoute != null) {
                ecoute.setVolume(volume.getValue());
            }
        });
        volumeTexte.setText(o.getVolume() + " %");

        ajouter(OutilsPage.titre(I18n.t("sa.titre")));
        ajouter(actifCheck);
        javax.swing.JComponent[] cases = new javax.swing.JComponent[6];
        cases[0] = OutilsPage.texte(I18n.t("sa.prieres"));
        for (int i = 0; i < 5; i++) {
            prieres[i] = OutilsPage.caseACocher(I18n.t("priere." + CLES[i]));
            prieres[i].setSelected(o.isSonPriere(i));
            cases[i + 1] = prieres[i];
        }
        syncPrieres(prieres, actifCheck.isSelected(), false);
        actifCheck.addActionListener(e -> syncPrieres(prieres, actifCheck.isSelected(), actifCheck.isSelected()));
        ajouter(OutilsPage.ligne(cases));
        ajouter(OutilsPage.separateur());
        general.ajouterA(this, I18n.t("sa.general"));
        fajr.ajouterA(this, I18n.t("sa.fajr"));
        ajouter(OutilsPage.ligne(OutilsPage.texte(I18n.t("sa.volume")), volume, volumeTexte));
        JButton enregistrer = OutilsPage.boutonVert(I18n.t("sa.enregistrer"), e -> onEnregistrer());
        enregistrer.setName("btnEnregistrerAdhan");
        JButton tester = OutilsPage.bouton(I18n.t("sa.tester"), e -> {
            if (onEnregistrer()) {
                arreterEcoute();
                SwingUtilities.invokeLater(Navigation::testerAdhan);
            }
        });
        tester.setName("btnTesterAdhan");
        ajouter(OutilsPage.ligne(enregistrer, tester));
        ajouter(messageLabel);
    }

    static void syncPrieres(JCheckBox[] prieres, boolean actif, boolean cocherToutes) {
        for (JCheckBox priere : prieres) {
            if (priere == null) {
                continue;
            }
            priere.setEnabled(actif);
            if (cocherToutes) {
                priere.setSelected(true);
            } else if (!actif) {
                priere.setSelected(false);
            }
        }
    }

    private boolean onEnregistrer() {
        if (actifCheck.isSelected() && general.chemin.isBlank() && fajr.chemin.isBlank()
                && com.tawkit.util.Son.adhanFourni("adhan").isBlank()) {
            OutilsPage.erreur(messageLabel, I18n.t("sa.manquant"));
            return false;
        }
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        o.setSonActif(actifCheck.isSelected());
        o.setFichierSon(general.chemin);
        o.setFichierSonFajr(fajr.chemin);
        o.setVolume(volume.getValue());
        for (int i = 0; i < 5; i++) {
            o.setSonPriere(i, prieres[i].isSelected());
        }
        optionsDAO.enregistrer(o.versMap());
        OutilsPage.succes(messageLabel, I18n.t("sa.ok"));
        return true;
    }

    private void arreterEcoute() {
        if (ecoute != null) {
            ecoute.arreter();
            ecoute = null;
        }
        general.majBouton();
        fajr.majBouton();
    }

    /** Un fichier d'adhan : choisir, écouter / arrêter, retirer. */
    private final class Fichier {
        String chemin = "";
        final JLabel nom = OutilsPage.texte("");
        final JButton ecouter;

        Fichier(String id) {
            nom.setForeground(com.tawkit.view.Theme.ADMIN_GRIS);
            ecouter = OutilsPage.bouton(I18n.t("sa.ecouter"), e -> basculerEcoute());
            ecouter.setName("btnEcouter_" + id);
        }

        void ajouterA(OutilsPage.Colonne page, String titre) {
            page.ajouter(OutilsPage.titre(titre));
            page.ajouter(OutilsPage.ligne(OutilsPage.bouton(I18n.t("sa.choisir"), e -> choisir()), ecouter,
                    OutilsPage.bouton(I18n.t("sa.retirer"), e -> {
                        arreterEcoute();
                        chemin = "";
                        majNom();
                    })));
            page.ajouter(nom);
            majNom();
        }

        void choisir() {
            JFileChooser choix = new JFileChooser();
            choix.setAcceptAllFileFilterUsed(false);   // seulement les extensions acceptées
            choix.setDialogTitle(I18n.t("sa.choisir"));
            choix.setFileFilter(new FileNameExtensionFilter(I18n.t("sa.filtre"), "mp3", "wav", "mpeg", "mpga"));
            if (choix.showOpenDialog(SonController.this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            File f = choix.getSelectedFile();
            if (f.length() > TAILLE_MAX) {
                OutilsPage.erreur(messageLabel, I18n.t("sa.tropGros"));
                return;
            }
            try {
                new Son(f.toPath());   // vérifie que le fichier peut être lu
                Files.createDirectories(DOSSIER_SONS);
                String propre = f.getName().replaceAll("[^A-Za-z0-9._-]", "_").replaceAll("(?i)\\.(mpeg|mpga)$", ".mp3");
                Path cible = DOSSIER_SONS.resolve(System.currentTimeMillis() + "_" + propre);
                Files.copy(f.toPath(), cible, StandardCopyOption.REPLACE_EXISTING);
                arreterEcoute();
                chemin = cible.toAbsolutePath().toString();
                majNom();
                messageLabel.setText("");
            } catch (IOException e) {
                OutilsPage.erreur(messageLabel, I18n.t("sn.illisible", e.getMessage()));
            }
        }

        void basculerEcoute() {
            if (ecoute != null && ecoute.enCours()) {
                arreterEcoute();
                return;
            }
            arreterEcoute();
            String fichier = chemin.isBlank()
                    ? com.tawkit.util.Son.adhanFourni(this == fajr ? "adhan-fajr" : "adhan") : chemin;
            if (fichier.isBlank() || !Files.isRegularFile(Path.of(fichier))) {
                OutilsPage.erreur(messageLabel, I18n.t("sn.aucun"));
                return;
            }
            try {
                ecoute = new Son(Path.of(fichier));
                ecoute.setVolume(volume.getValue());
                Son joue = ecoute;
                ecoute.setQuandTermine(() -> SwingUtilities.invokeLater(() -> {
                    if (ecoute == joue) {
                        ecoute = null;
                    }
                    general.majBouton();
                    fajr.majBouton();
                }));
                ecoute.jouer();
                ecouter.setText(I18n.t("sa.stop"));
            } catch (IOException | RuntimeException e) {
                OutilsPage.erreur(messageLabel, I18n.t("sn.illisible", e.getMessage()));
            }
        }

        void majBouton() {
            ecouter.setText(I18n.t("sa.ecouter"));
        }

        void majNom() {
            // Rien n'est écrit quand aucun fichier n'est choisi (l'adhan fourni est alors utilisé)
            nom.setVisible(!chemin.isBlank());
            nom.setText(chemin.isBlank() ? "" : I18n.t("sn.fichier", Path.of(chemin).getFileName()));
        }
    }

    /** La page se ferme : on arrête l'écoute. */
    @Override
    public void removeNotify() {
        if (ecoute != null) {
            ecoute.arreter();
            ecoute = null;
        }
        super.removeNotify();
    }
}
