package com.tawkit.controller;

import com.tawkit.exception.AuthenticationException;
import com.tawkit.util.I18n;
import com.tawkit.view.Theme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

/**
 * Connexion de l'administrateur, en forme de mihrab : l'écran des fidèles reste visible
 * (assombri) et un arc vert bordé d'or monte du bas de l'écran, avec le croissant en haut.
 * Un clic en dehors de l'arc referme la connexion.
 */
public class LoginController extends JPanel {

    private static final Color VERT = new Color(0x145A46);
    private static final Color OR = Theme.GOLD;

    private final OutilsPage.Champ usernameField = new OutilsPage.Champ(I18n.t("login.05"), 20);
    private final OutilsPage.ChampMdp passwordField = new OutilsPage.ChampMdp(I18n.t("login.06"), 20);
    private final TexteCentre errorLabel = new TexteCentre();
    private final JPanel boite = new JPanel();
    // ----- Mot de passe oublié -----
    private final JPanel boiteRecup = new JPanel();
    private final OutilsPage.Champ recupIdentifiant = new OutilsPage.Champ(I18n.t("login.05"), 20);
    private final OutilsPage.Champ recupReponse = new OutilsPage.Champ(I18n.t("rc.reponse"), 20);
    private final OutilsPage.ChampMdp recupNouveau = new OutilsPage.ChampMdp(I18n.t("rc.nouveau"), 20);
    private final OutilsPage.ChampMdp recupConfirmation = new OutilsPage.ChampMdp(I18n.t("rc.confirmer"), 20);
    private final TexteCentre recupMessage = new TexteCentre();
    private final TexteCentre recupQuestion = new TexteCentre();
    private JComponent[] champsRecup = new JComponent[0];
    private final Rectangle2D.Double arc = new Rectangle2D.Double();

    /** Construit l'écran de connexion (arc « mihrab ») et la partie « mot de passe oublié ». */
    public LoginController() {
        setLayout(null);
        setOpaque(false);
        usernameField.setName("usernameField");
        passwordField.setName("passwordField");
        errorLabel.setName("errorLabel");
        errorLabel.setForeground(new Color(0xffb4a8));
        errorLabel.setFont(Theme.police(Font.PLAIN, 13));
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        boite.setOpaque(false);
        boite.setLayout(new BoxLayout(boite, BoxLayout.Y_AXIS));
        JLabel titre = libelle(I18n.t("login.02"), Font.BOLD, 24, Color.WHITE);
        JLabel arabe = libelle(I18n.t("login.03"), Font.PLAIN, 19, OR);
        JLabel aide = libelle(I18n.t("login.04"), Font.PLAIN, 13, new Color(255, 255, 255, 170));
        OutilsPage.Bouton entrer = new OutilsPage.Bouton(I18n.t("login.07"), OR, Theme.DARK_GREEN);
        entrer.setName("btnConnexion");
        entrer.addActionListener(e -> onLogin());
        JButton fermer = OutilsPage.lien(I18n.t("login.08"), new Color(255, 255, 255, 190), 14);
        fermer.setName("btnFermerConnexion");
        fermer.addActionListener(e -> Navigation.fermerPanneau());
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> onLogin());

        boite.add(new Croissant());
        boite.add(Box.createVerticalStrut(12));
        ajouter(titre, 4);
        if (!titre.getText().equals(arabe.getText()) && !arabe.getText().isBlank()) {
            ajouter(arabe, 6);
        }
        ajouter(aide, 18);
        ajouter(usernameField, 10);
        ajouter(OutilsPage.avecOeil(passwordField), 16);
        ajouter(entrer, 8);
        JButton oublie = OutilsPage.lien(I18n.t("rc.oublie"), OR, 14);
        oublie.setName("btnMotDePasseOublie");
        oublie.addActionListener(e -> montrerRecuperation(true));
        ajouter(oublie, 2);
        ajouter(fermer, 6);
        ajouter(errorLabel, 0);
        add(boite);
        OutilsPage.orienter(boite);
        construireRecuperation();

        // Clic sur l'écran assombri, en dehors de l'arc : on referme
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!formeArc().contains(e.getPoint())) {
                    Navigation.fermerPanneau();
                }
            }
        });
    }

    /** Ajoute un élément à la boîte de connexion, avec un espace en dessous. */
    private void ajouter(JComponent c, int espace) {
        ajouter(boite, c, espace);
    }

    /** Ajoute un élément centré à une boîte, avec un espace en dessous. */
    private static void ajouter(JPanel dans, JComponent c, int espace) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        if (c instanceof TexteCentre zone) {
            // Texte sur plusieurs lignes : largeur fixe, hauteur selon le texte (jamais coupé)
            zone.setSize(300, Short.MAX_VALUE);
            zone.setMaximumSize(new Dimension(300, Integer.MAX_VALUE));
        } else if (c instanceof javax.swing.JTextField || c instanceof OutilsPage.Bouton || c instanceof JPanel) {
            c.setMaximumSize(new Dimension(300, 40));
            c.setPreferredSize(new Dimension(300, 40));
        }
        dans.add(c);
        if (espace > 0) {
            dans.add(Box.createVerticalStrut(espace));
        }
    }

    // ---------- Mot de passe oublié (question secrète) ----------

    /** Construit la boîte « Nouveau mot de passe » (question secrète). */
    private void construireRecuperation() {
        boiteRecup.setOpaque(false);
        boiteRecup.setLayout(new BoxLayout(boiteRecup, BoxLayout.Y_AXIS));
        boiteRecup.setVisible(false);
        recupIdentifiant.setName("recupIdentifiant");
        recupReponse.setName("recupReponse");
        recupNouveau.setName("recupNouveau");
        recupConfirmation.setName("recupConfirmation");
        recupMessage.setName("recupMessage");
        recupMessage.setForeground(new Color(0xffb4a8));
        recupMessage.setFont(Theme.police(Font.PLAIN, 13));
        recupQuestion.setForeground(OR);
        recupQuestion.setFont(Theme.police(Font.BOLD, 15));
        recupQuestion.setName("recupQuestion");
        OutilsPage.Bouton valider = new OutilsPage.Bouton(I18n.t("rc.valider"), OR, Theme.DARK_GREEN);
        valider.setName("btnReinitialiser");
        valider.addActionListener(e -> onReinitialiser());
        JButton retour = OutilsPage.lien(I18n.t("rc.retour"), new Color(255, 255, 255, 190), 14);
        retour.setName("btnRetourConnexion");
        retour.addActionListener(e -> montrerRecuperation(false));
        recupConfirmation.addActionListener(e -> onReinitialiser());
        ajouter(boiteRecup, libelle(I18n.t("rc.titre"), Font.BOLD, 22, Color.WHITE), 10);
        ajouter(boiteRecup, recupQuestion, 8);
        ajouter(boiteRecup, recupIdentifiant, 8);
        ajouter(boiteRecup, recupReponse, 12);
        ajouter(boiteRecup, OutilsPage.avecOeil(recupNouveau), 8);
        ajouter(boiteRecup, OutilsPage.avecOeil(recupConfirmation), 14);
        ajouter(boiteRecup, valider, 6);
        champsRecup = new JComponent[] {recupIdentifiant, recupReponse, recupNouveau, recupConfirmation, valider};
        ajouter(boiteRecup, retour, 4);
        ajouter(boiteRecup, recupMessage, 0);
        add(boiteRecup);
        OutilsPage.orienter(boiteRecup);
    }

    /** Passe de la connexion à la récupération du mot de passe (true) ou revient (false). */
    private void montrerRecuperation(boolean oui) {
        if (oui) {
            boolean configuree = new com.tawkit.service.RecuperationService().estConfiguree();
            // Une seule question pour tous, affichée dans la langue choisie.
            // Sans question enregistrée, le formulaire ne sert à rien : on n'affiche que l'explication.
            recupQuestion.setText(configuree ? OutilsPage.question() : I18n.t("rc.aucune"));
            for (JComponent c : champsRecup) {
                c.setVisible(configuree);
            }
            recupMessage.setText("");
            recupIdentifiant.setText(usernameField.getText());
        }
        boite.setVisible(!oui);
        boiteRecup.setVisible(oui);
        revalidate();
        doLayout();
        repaint();
        (oui ? recupIdentifiant : usernameField).requestFocusInWindow();
    }

    /** Bouton « Changer le mot de passe » de la récupération : vérifie la réponse puis remplace le mot de passe. */
    private void onReinitialiser() {
        com.tawkit.service.RecuperationService service = new com.tawkit.service.RecuperationService();
        // Pas de question enregistrée (ancienne base) : impossible de réinitialiser ici
        if (!service.estConfiguree()) {
            recupMessage.setText(I18n.t("rc.aucune"));
            return;
        }
        char[] reponse = recupReponse.getText().toCharArray();
        char[] nouveau = recupNouveau.getPassword();
        char[] confirmation = recupConfirmation.getPassword();
        try {
            // Vérifie l'identifiant et la réponse (5 erreurs → 15 min d'attente), puis enregistre le nouveau mot de passe
            service.reinitialiser(recupIdentifiant.getText(), reponse, nouveau, confirmation);
            // Retour à la connexion, identifiant déjà rempli, message de réussite en vert
            usernameField.setText(recupIdentifiant.getText().trim());
            montrerRecuperation(false);
            errorLabel.setForeground(new Color(0x9be7b0));
            errorLabel.setText(I18n.t("rc.ok"));
            passwordField.requestFocusInWindow();
        } catch (AuthenticationException | com.tawkit.exception.ValidationException e) {
            recupMessage.setText(e.getMessage());
        } finally {
            // Réponse et mots de passe effacés de la mémoire et des champs
            Arrays.fill(reponse, ' ');
            Arrays.fill(nouveau, ' ');
            Arrays.fill(confirmation, ' ');
            recupReponse.setText("");
            recupNouveau.setText("");
            recupConfirmation.setText("");
        }
    }

    /** Crée un texte avec sa police et sa couleur. */
    private static JLabel libelle(String texte, int style, int taille, Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.police(style, taille));
        l.setForeground(couleur);
        return l;
    }

    void focusIdentifiant() {
        usernameField.requestFocusInWindow();
    }

    /** Dimensions de l'arc : centré, posé sur le bas de l'écran. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        double largeur = Math.max(340, Math.min(460, w * 0.36));
        double hauteur = Math.min(h - 30, Math.max(520, h * 0.86));
        arc.setRect((w - largeur) / 2, h - hauteur, largeur, hauteur);
        JPanel visible = boiteRecup.isVisible() ? boiteRecup : boite;
        // Largeur connue avant de mesurer : les textes sur plusieurs lignes ne sont plus coupés
        for (TexteCentre zone : new TexteCentre[] {errorLabel, recupQuestion, recupMessage}) {
            zone.setSize(300, Short.MAX_VALUE);
        }
        Dimension d = visible.getPreferredSize();
        int y = (int) (arc.y + largeur * (visible == boite ? 0.30 : 0.16));
        int dispo = (int) (h - y - 20);
        visible.setBounds((int) (arc.x + (largeur - 320) / 2), Math.max((int) arc.y + 30, y + Math.max(0, (dispo - d.height) / 3)),
                320, Math.min(d.height + 10, h - y));
    }

    /** Arc du mihrab : rectangle + demi-cercle en haut. */
    private Area formeArc() {
        double r = arc.width / 2;
        Area a = new Area(new Rectangle2D.Double(arc.x, arc.y + r, arc.width, arc.height - r + 2));
        a.add(new Area(new Ellipse2D.Double(arc.x, arc.y, arc.width, arc.width)));
        return a;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(0, 0, 0, 115));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(VERT);
        g2.fill(formeArc());
        // Bordure dorée : les deux côtés et le haut (pas le bas)
        double r = arc.width / 2;
        Path2D bord = new Path2D.Double();
        bord.moveTo(arc.x + 1.5, arc.y + arc.height + 2);
        bord.lineTo(arc.x + 1.5, arc.y + r);
        bord.append(new java.awt.geom.Arc2D.Double(arc.x + 1.5, arc.y + 1.5, arc.width - 3, arc.width - 3, 180, -180,
                java.awt.geom.Arc2D.OPEN), true);
        bord.lineTo(arc.x + arc.width - 1.5, arc.y + arc.height + 2);
        g2.setColor(OR);
        g2.setStroke(new BasicStroke(3f));
        g2.draw(bord);
        // Deuxième filet doré, plus fin, à l'intérieur (comme un mihrab)
        double m = 12;
        Path2D filet = new Path2D.Double();
        filet.moveTo(arc.x + m, arc.y + arc.height + 2);
        filet.lineTo(arc.x + m, arc.y + r);
        filet.append(new java.awt.geom.Arc2D.Double(arc.x + m, arc.y + m, arc.width - 2 * m, arc.width - 2 * m, 180, -180,
                java.awt.geom.Arc2D.OPEN), true);
        filet.lineTo(arc.x + arc.width - m, arc.y + arc.height + 2);
        g2.setColor(Theme.alpha(OR, 0.35));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(filet);
        g2.dispose();
    }

    /** Bouton « Se connecter » (ou Entrée) : vérifie l'identifiant et le mot de passe. */
    private void onLogin() {
        errorLabel.setForeground(new Color(0xffb4a8));
        // Champ vide : on le dit tout de suite, sans interroger la base
        if (usernameField.getText().isBlank() || passwordField.getPassword().length == 0) {
            errorLabel.setText(I18n.t("lg.vide"));
            return;
        }
        char[] mdp = passwordField.getPassword();                  // mot de passe en char[] (effaçable)
        try {
            Navigation.auth().login(usernameField.getText(), mdp);  // DatabaseAuthService : vérifie le hash
            Navigation.afficherAdministration();                    // bon mot de passe → liste des rubriques
        } catch (AuthenticationException e) {
            errorLabel.setText(e.getMessage());                     // « Identifiant ou mot de passe incorrect »
        } finally {
            Arrays.fill(mdp, ' ');                                  // efface le mot de passe de la mémoire
            passwordField.setText("");
        }
    }

    /** Croissant de lune dans un cercle doré. */
    private static final class Croissant extends JComponent {
        Croissant() {
            setPreferredSize(new Dimension(56, 56));
            setMaximumSize(new Dimension(56, 56));
            setAlignmentX(Component.CENTER_ALIGNMENT);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(OR);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(new Ellipse2D.Double(2, 2, 51, 51));
            Area lune = new Area(new Ellipse2D.Double(15, 13, 28, 28));
            lune.subtract(new Area(new Ellipse2D.Double(22, 9, 26, 26)));
            g2.fill(lune);
            g2.dispose();
        }
    }

    /** Texte sur plusieurs lignes, centré dans l'arc (messages d'erreur, question secrète). */
    static final class TexteCentre extends javax.swing.JTextPane {
        TexteCentre() {
            setUI(new javax.swing.plaf.basic.BasicTextPaneUI());   // fond transparent, aussi avec Nimbus
            setEditable(false);
            setFocusable(false);
            setOpaque(false);
            setBorder(null);
            setBackground(new Color(0, 0, 0, 0));
        }

        @Override
        public void setText(String texte) {
            super.setText(texte);
            javax.swing.text.SimpleAttributeSet centre = new javax.swing.text.SimpleAttributeSet();
            javax.swing.text.StyleConstants.setAlignment(centre, javax.swing.text.StyleConstants.ALIGN_CENTER);
            getStyledDocument().setParagraphAttributes(0, getDocument().getLength(), centre, false);
            revalidate();
            java.awt.Container parent = getParent();
            if (parent != null) {
                parent.revalidate();
                parent.repaint();
            }
        }
    }
}
