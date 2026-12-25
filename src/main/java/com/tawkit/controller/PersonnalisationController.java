package com.tawkit.controller;

import com.tawkit.dao.OptionsDAO;
import com.tawkit.dao.SettingsDAO;
import com.tawkit.exception.ValidationException;
import com.tawkit.model.DisplaySettings;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.util.I18n;
import com.tawkit.view.Theme;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Page « Apparence de l'écran » : thème, couleurs, taille, image de fond, éléments affichés. */
public class PersonnalisationController extends OutilsPage.Colonne {

    private static final long TAILLE_MAX_IMAGE = 5L * 1024 * 1024; // 5 Mo (EF-A22)
    private static final Pattern FORMAT_COULEUR = Pattern.compile("^#[0-9A-Fa-f]{6}$");
    private static final Path DOSSIER_IMAGES = Path.of(System.getProperty("user.home"), ".tawkit", "images");
    private static final String[][] THEMES = {
            {"th.SOMBRE", "SOMBRE", "#0B3D2E", "#FFFFFF", "#F5C542"},
            {"th.ROUGE", "ROUGE", "#7A1016", "#FFFFFF", "#E9C46A"},
            {"th.BLEU", "BLEU", "#0D1B2A", "#FFFFFF", "#F2C14E"},
            {"th.NOIR", "NOIR", "#111111", "#F1F1F1", "#F5C542"},
            {"th.CLAIR", "CLAIR", "#F5F5F5", "#222222", "#16A085"}
    };

    private final JComboBox<String> themeCombo = new JComboBox<>();
    private final BoutonCouleur fondPicker = new BoutonCouleur();
    private final BoutonCouleur textePicker = new BoutonCouleur();
    private final BoutonCouleur accentPicker = new BoutonCouleur();
    private final JComboBox<String> tailleCombo = new JComboBox<>();
    private final JLabel imageLabel = OutilsPage.texte(I18n.t("personnalisation.10"));
    private final JCheckBox dateGregCheck = OutilsPage.caseACocher(I18n.t("personnalisation.12"));
    private final JCheckBox dateHijriCheck = OutilsPage.caseACocher(I18n.t("personnalisation.13"));
    private final JCheckBox jourCheck = OutilsPage.caseACocher(I18n.t("personnalisation.14"));
    private final JCheckBox compteCheck = OutilsPage.caseACocher(I18n.t("personnalisation.15"));
    private final JCheckBox messagesCheck = OutilsPage.caseACocher(I18n.t("personnalisation.16"));
    private final JCheckBox chouroukCheck = OutilsPage.caseACocher(I18n.t("personnalisation.17"));
    private final JCheckBox iqamaCheck = OutilsPage.caseACocher(I18n.t("personnalisation.18"));
    private final Apercu apercu = new Apercu();
    private final JTextArea messageLabel = OutilsPage.message();

    private final OptionsDAO optionsDAO = new OptionsDAO();
    private final SettingsDAO settingsDAO = new SettingsDAO();
    private File imageChoisie;
    private String cheminImageEnregistree = "";
    private boolean chargementEnCours = false;

    public PersonnalisationController() {
        super(10);
        for (String[] t : THEMES) {
            themeCombo.addItem(I18n.t(t[0]));
        }
        tailleCombo.addItem(I18n.t("ps.PETIT"));
        tailleCombo.addItem(I18n.t("ps.MOYEN"));
        tailleCombo.addItem(I18n.t("ps.GRAND"));
        themeCombo.setName("themeCombo");
        imageLabel.setForeground(Theme.ADMIN_GRIS);

        ajouter(OutilsPage.titre(I18n.t("personnalisation.01")));
        ajouter(OutilsPage.ligne(themeCombo));
        ajouter(OutilsPage.titre(I18n.t("personnalisation.02")));
        ajouter(OutilsPage.ligne(etiquette("personnalisation.03"), fondPicker));
        ajouter(OutilsPage.ligne(etiquette("personnalisation.04"), textePicker));
        ajouter(OutilsPage.ligne(etiquette("personnalisation.05"), accentPicker));
        ajouter(OutilsPage.titre(I18n.t("personnalisation.06")));
        ajouter(OutilsPage.ligne(tailleCombo));
        ajouter(OutilsPage.titre(I18n.t("personnalisation.07")));
        ajouter(OutilsPage.ligne(OutilsPage.bouton(I18n.t("personnalisation.08"), e -> onChoisirImage()),
                OutilsPage.bouton(I18n.t("personnalisation.09"), e -> onRetirerImage()), imageLabel));
        ajouter(OutilsPage.titre(I18n.t("personnalisation.11")));
        for (JCheckBox c : new JCheckBox[] {dateGregCheck, dateHijriCheck, jourCheck, compteCheck, messagesCheck,
                chouroukCheck, iqamaCheck}) {
            ajouter(c);
        }
        ajouter(OutilsPage.titre(I18n.t("personnalisation.19")));
        ajouter(OutilsPage.ligne(apercu));
        JButton enregistrer = OutilsPage.boutonVert(I18n.t("personnalisation.22"), e -> onEnregistrer());
        enregistrer.setName("btnEnregistrer");
        ajouter(OutilsPage.ligne(enregistrer, OutilsPage.bouton(I18n.t("personnalisation.23"), e -> onRestaurer())));
        ajouter(messageLabel);

        remplirFormulaire(settingsDAO.loadDisplaySettings());
        themeCombo.addActionListener(e -> {
            if (!chargementEnCours) {
                appliquerTheme((String) themeCombo.getSelectedItem());
            }
        });
        tailleCombo.addActionListener(e -> apercu.repaint());
    }

    private static JLabel etiquette(String cle) {
        JLabel l = OutilsPage.texte(I18n.t(cle));
        l.setPreferredSize(new Dimension(150, l.getPreferredSize().height));
        return l;
    }

    private void remplirFormulaire(DisplaySettings reglages) {
        chargementEnCours = true;
        try {
            String[] theme = theme(reglages.getTheme());
            themeCombo.setSelectedItem(I18n.t(theme[0]));
            tailleCombo.setSelectedItem(libelleTaille(reglages.getFontSize()));
            fondPicker.setCouleur(couleurOuDefaut(reglages.getBackgroundColor(), theme[2]));
            textePicker.setCouleur(couleurOuDefaut(reglages.getTextColor(), theme[3]));
            accentPicker.setCouleur(couleurOuDefaut(reglages.getHighlightColor(), theme[4]));
            OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
            chouroukCheck.setSelected(o.isAfficherChourouk());
            iqamaCheck.setSelected(o.isAfficherIqama());
            imageChoisie = null;
            cheminImageEnregistree = reglages.getBackgroundImage() == null ? "" : reglages.getBackgroundImage().trim();
            imageLabel.setText(cheminImageEnregistree.isEmpty()
                    ? I18n.t("ps.aucuneImage") : Path.of(cheminImageEnregistree).getFileName().toString());
            dateGregCheck.setSelected(reglages.isShowGregorianDate());
            dateHijriCheck.setSelected(reglages.isShowHijriDate());
            jourCheck.setSelected(reglages.isShowWeekday());
            compteCheck.setSelected(reglages.isShowCountdown());
            messagesCheck.setSelected(reglages.isShowMessages());
        } finally {
            chargementEnCours = false;
        }
        apercu.chargerImage();
    }

    private void appliquerTheme(String libelle) {
        String[] t = THEMES[0];
        for (String[] candidat : THEMES) {
            if (I18n.t(candidat[0]).equals(libelle)) {
                t = candidat;
            }
        }
        fondPicker.setCouleur(Color.decode(t[2]));
        textePicker.setCouleur(Color.decode(t[3]));
        accentPicker.setCouleur(Color.decode(t[4]));
    }

    private static String[] theme(String code) {
        for (String[] t : THEMES) {
            if (t[1].equalsIgnoreCase(code == null ? "" : code)) {
                return t;
            }
        }
        return THEMES[0];
    }

    private static String codeTheme(String libelle) {
        for (String[] t : THEMES) {
            if (I18n.t(t[0]).equals(libelle)) {
                return t[1];
            }
        }
        return THEMES[0][1];
    }

    private void onChoisirImage() {
        JFileChooser choix = new JFileChooser();
        choix.setAcceptAllFileFilterUsed(false);   // seulement les extensions acceptées
        choix.setDialogTitle(I18n.t("ps.choisirImage"));
        choix.setFileFilter(new FileNameExtensionFilter(I18n.t("ps.filtre"), "png", "jpg", "jpeg"));
        if (choix.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return; // l'utilisateur a annulé
        }
        File fichier = choix.getSelectedFile();
        if (!extensionValide(fichier.getName())) {
            OutilsPage.erreur(messageLabel, I18n.t("ps.format"));
            return;
        }
        if (fichier.length() > TAILLE_MAX_IMAGE) {
            OutilsPage.erreur(messageLabel, I18n.t("ps.tropGrosse"));
            return;
        }
        imageChoisie = fichier;
        imageLabel.setText(fichier.getName());
        messageLabel.setText("");
        apercu.chargerImage();
    }

    private void onRetirerImage() {
        imageChoisie = null;
        cheminImageEnregistree = "";
        imageLabel.setText(I18n.t("ps.aucuneImage"));
        apercu.chargerImage();
    }

    private void onEnregistrer() {
        try {
            String fond = validerCouleur(Theme.toHex(fondPicker.couleur), I18n.t("ps.champFond"));
            String texte = validerCouleur(Theme.toHex(textePicker.couleur), I18n.t("ps.champTexte"));
            String accent = validerCouleur(Theme.toHex(accentPicker.couleur), I18n.t("ps.champAccent"));
            if (imageChoisie != null) {
                cheminImageEnregistree = copierImageDansApplication(imageChoisie);
                imageChoisie = null;
            }
            DisplaySettings reglages = settingsDAO.loadDisplaySettings();
            reglages.setTheme(codeTheme((String) themeCombo.getSelectedItem()));
            reglages.setBackgroundColor(fond);
            reglages.setTextColor(texte);
            reglages.setHighlightColor(accent);
            reglages.setBackgroundImage(cheminImageEnregistree);
            reglages.setFontSize(codeTaille((String) tailleCombo.getSelectedItem()));
            reglages.setShowGregorianDate(dateGregCheck.isSelected());
            reglages.setShowHijriDate(dateHijriCheck.isSelected());
            reglages.setShowWeekday(jourCheck.isSelected());
            reglages.setShowCountdown(compteCheck.isSelected());
            reglages.setShowMessages(messagesCheck.isSelected());
            settingsDAO.saveDisplaySettings(reglages);
            OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
            o.setAfficherChourouk(chouroukCheck.isSelected());
            o.setAfficherIqama(iqamaCheck.isSelected());
            optionsDAO.enregistrer(o.versMap());
            OutilsPage.succes(messageLabel, I18n.t("ps.ok"));
        } catch (ValidationException | IOException e) {
            OutilsPage.erreur(messageLabel, I18n.t("ps.echec", e.getMessage()));
        }
    }

    private void onRestaurer() {
        if (OutilsPage.confirmer(this, I18n.t("ps.confirmerDefaut"))) {
            DisplaySettings reglages = settingsDAO.loadDisplaySettings();
            reglages.resetDefaults();
            settingsDAO.saveDisplaySettings(reglages);
            remplirFormulaire(reglages);
            OutilsPage.succes(messageLabel, I18n.t("ps.defaut"));
        }
    }

    /** L'image est copiée dans le dossier de l'application : l'original peut être déplacé ensuite. */
    private String copierImageDansApplication(File source) throws IOException {
        Files.createDirectories(DOSSIER_IMAGES);
        String nom = source.getName().replaceAll("[^A-Za-z0-9._-]", "_");
        Path cible = DOSSIER_IMAGES.resolve(System.currentTimeMillis() + "_" + nom);
        Files.copy(source.toPath(), cible, StandardCopyOption.REPLACE_EXISTING);
        return cible.toAbsolutePath().toString();
    }

    private static boolean extensionValide(String nom) {
        String min = nom.toLowerCase();
        return min.endsWith(".png") || min.endsWith(".jpg") || min.endsWith(".jpeg");
    }

    private static String validerCouleur(String couleur, String nomChamp) throws ValidationException {
        if (couleur == null || !FORMAT_COULEUR.matcher(couleur).matches()) {
            throw new ValidationException(I18n.t("ps.couleur", nomChamp));
        }
        return couleur;
    }

    private static Color couleurOuDefaut(String valeur, String defaut) {
        return Theme.parseColor(valeur, Color.decode(defaut));
    }

    private static String libelleTaille(String code) {
        String c = code == null ? "MOYEN" : code.toUpperCase();
        return I18n.t("ps." + (c.equals("PETIT") || c.equals("GRAND") ? c : "MOYEN"));
    }

    private static String codeTaille(String libelle) {
        if (I18n.t("ps.PETIT").equals(libelle)) {
            return "PETIT";
        }
        return I18n.t("ps.GRAND").equals(libelle) ? "GRAND" : "MOYEN";
    }

    /** Bouton qui montre une couleur ; un clic ouvre le sélecteur de couleur. */
    private final class BoutonCouleur extends JButton {
        Color couleur = Color.WHITE;

        BoutonCouleur() {
            setPreferredSize(new Dimension(150, 32));
            setFocusPainted(false);
            addActionListener(e -> {
                Color choisie = JColorChooser.showDialog(this, I18n.t("personnalisation.02"), couleur);
                if (choisie != null) {
                    setCouleur(choisie);
                }
            });
        }

        void setCouleur(Color c) {
            couleur = c;
            setText(Theme.toHex(c));
            apercu.repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(couleur);
            g.fillRoundRect(8, 7, 18, getHeight() - 14, 4, 4);
            g.setColor(Theme.ADMIN_BORD);
            g.drawRoundRect(8, 7, 18, getHeight() - 14, 4, 4);
        }
    }

    /** Aperçu de l'écran : fond (ou image), heure et prochaine prière aux couleurs choisies. */
    private final class Apercu extends JPanel {
        private BufferedImage image;

        Apercu() {
            setPreferredSize(new Dimension(420, 130));
            setOpaque(false);
        }

        void chargerImage() {
            image = null;
            Path p = imageChoisie != null ? imageChoisie.toPath()
                    : cheminImageEnregistree.isEmpty() ? null : Path.of(cheminImageEnregistree);
            if (p != null && Files.isRegularFile(p)) {
                try {
                    image = ImageIO.read(p.toFile());
                } catch (IOException ignored) {
                    image = null;
                }
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setClip(new java.awt.geom.RoundRectangle2D.Double(0, 0, w, h, 12, 12));
            g2.setColor(fondPicker.couleur);
            g2.fillRect(0, 0, w, h);
            if (image != null) {
                double e = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
                int iw = (int) (image.getWidth() * e);
                int ih = (int) (image.getHeight() * e);
                g2.drawImage(image.getScaledInstance(iw, ih, Image.SCALE_FAST), (w - iw) / 2, (h - ih) / 2, null);
            }
            String taille = codeTaille((String) tailleCombo.getSelectedItem());
            double f = switch (taille) {
                case "PETIT" -> 0.8;
                case "GRAND" -> 1.25;
                default -> 1.0;
            };
            centrer(g2, I18n.t("personnalisation.20"), Theme.police(Font.BOLD, 36 * f), textePicker.couleur, h / 2 - 4);
            centrer(g2, I18n.t("personnalisation.21"), Theme.police(Font.BOLD, 16 * f), accentPicker.couleur,
                    h / 2 + (int) (26 * f));
            g2.dispose();
        }

        private void centrer(Graphics2D g2, String s, Font f, Color c, int y) {
            g2.setFont(f);
            g2.setColor(c);
            g2.drawString(s, (getWidth() - g2.getFontMetrics().stringWidth(s)) / 2, y);
        }
    }
}
