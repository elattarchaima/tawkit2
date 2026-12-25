package com.tawkit.controller;

import com.tawkit.util.I18n;
import com.tawkit.view.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Supplier;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/**
 * Panneau d'administration sombre (comme Tawkit) : la liste des rubriques,
 * puis la rubrique choisie avec « ‹ Retour » pour revenir à la liste.
 */
public class AdminController extends JPanel {

    private final JButton btnRetour = OutilsPage.lien(I18n.t("admin.01"), Theme.ADMIN_OR, 14);
    private final JLabel enTete = new JLabel(I18n.t("admin.02"));
    private final JPanel centre = new JPanel(new BorderLayout());
    private JLabel etatPleinEcran;

    /** Panneau d'administration : barre du haut (Retour, titre, ✕) et contenu (liste ou page). */
    public AdminController() {
        super(new BorderLayout());
        setBackground(Theme.ADMIN_FOND);

        // ----- Barre du haut : ‹ Retour, titre, ✕ -----
        JPanel haut = new JPanel(new BorderLayout(10, 0));
        haut.setBackground(Theme.ADMIN_BARRE);
        haut.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.ADMIN_BORD),
                BorderFactory.createEmptyBorder(8, 12, 8, 8)));
        btnRetour.setName("btnRetour");
        btnRetour.addActionListener(e -> afficherListe());
        enTete.setForeground(Theme.ADMIN_GRIS);
        enTete.setFont(Theme.police(Font.BOLD, 12));
        JButton fermer = OutilsPage.lien("✕", Theme.ADMIN_GRIS, 17);
        fermer.setName("btnFermer");
        fermer.setToolTipText(I18n.t("admin.03"));
        fermer.addActionListener(e -> Navigation.fermerPanneau());
        JPanel gauche = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEADING, 4, 0));
        gauche.setOpaque(false);
        gauche.add(btnRetour);
        gauche.add(enTete);
        haut.add(gauche, BorderLayout.CENTER);
        haut.add(fermer, BorderLayout.LINE_END);
        add(haut, BorderLayout.NORTH);

        centre.setOpaque(false);
        add(centre, BorderLayout.CENTER);
        afficherListe();
    }

    // ---------- Liste des rubriques ----------

    /** Affiche la liste des 13 rubriques. */
    private void afficherListe() {
        btnRetour.setVisible(false);
        enTete.setText(I18n.t("admin.02"));
        JPanel liste = new JPanel(new GridLayout(0, 1, 0, 1));
        liste.setOpaque(false);
        Rubrique plein = new Rubrique(I18n.t("admin.04"), "توسيع الشاشة", "btnPleinEcran", true, () -> {
            Navigation.basculerPleinEcran();
            majEtatPleinEcran();
        });
        etatPleinEcran = plein.etat;
        majEtatPleinEcran();
        liste.add(plein);
        liste.add(rubrique("admin.18", "اللغة", "btnLangue", "pt.langue", LangueController::new));
        liste.add(rubrique("admin.05", "مواقيت الصلاة", "btnHoraires", "pt.horaires", HorairesController::new));
        liste.add(rubrique("admin.06", "ضبط الأذان والإقامة", "btnAdhan", "pt.adhan", AdhanController::new));
        liste.add(rubrique("admin.07", "ضبط إخفاء الشاشة", "btnEcranPriere", "pt.ecranpriere", EcranPriereController::new));
        liste.add(rubrique("admin.08", "موقع المسجد", "btnMosquee", "pt.mosquee", MosqueeController::new));
        liste.add(rubrique("admin.09", "إعلانات المسجد", "btnMessages", "pt.messages", MessagesController::new));
        liste.add(rubrique("admin.10", "خلفية الشاشة", "btnPersonnalisation", "pt.personnalisation", PersonnalisationController::new));
        liste.add(rubrique("admin.11", "صوت الأذان", "btnSon", "pt.son", SonController::new));
        liste.add(rubrique("admin.12", "تصدير واستيراد", "btnSauvegarde", "pt.sauvegarde", SauvegardeController::new));
        liste.add(rubrique("admin.13", "الإعدادات", "btnParametres", "pt.parametres", ParametresController::new));
        liste.add(rubrique("admin.14", "اختصارات", "btnRaccourcis", "pt.raccourcis", RaccourcisController::new));
        liste.add(rubrique("admin.15", "معلومات عن البرنامج", "btnApropos", "pt.apropos", AproposController::new));

        // La liste prend toute la largeur du panneau (aussi en arabe, où la vue est alignée à droite)
        JPanel colonne = new ColonnePleineLargeur();
        colonne.setOpaque(false);
        colonne.add(liste, BorderLayout.NORTH);
        colonne.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        // ----- Bas : rappel + FERMER ET VERROUILLER -----
        JPanel bas = new JPanel();
        bas.setLayout(new BoxLayout(bas, BoxLayout.Y_AXIS));
        bas.setOpaque(false);
        bas.setBorder(BorderFactory.createEmptyBorder(8, 16, 16, 16));
        JLabel rappel = new JLabel(I18n.t("admin.16"));
        rappel.setForeground(Theme.ADMIN_GRIS);
        rappel.setFont(Theme.police(Font.PLAIN, 12));
        rappel.setAlignmentX(Component.CENTER_ALIGNMENT);
        OutilsPage.Bouton verrouiller = OutilsPage.boutonOr(I18n.t("admin.17"), e -> Navigation.fermerPanneau());
        verrouiller.setName("btnVerrouiller");
        verrouiller.setAlignmentX(Component.CENTER_ALIGNMENT);
        verrouiller.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        bas.add(rappel);
        bas.add(Box.createVerticalStrut(8));
        bas.add(verrouiller);

        JScrollPane defilement = defilement(colonne);
        centre.removeAll();
        centre.add(defilement, BorderLayout.CENTER);
        centre.add(bas, BorderLayout.SOUTH);
        OutilsPage.orienter(centre);
        centre.revalidate();
        centre.repaint();
        Navigation.ajusterLargeurPanneau(false);
    }

    /** Crée une ligne de la liste qui ouvre une page. */
    private Rubrique rubrique(String cle, String arabe, String nom, String cleTitre, Supplier<JComponent> page) {
        return new Rubrique(I18n.t(cle), arabe, nom, false, () -> afficherPage(I18n.t(cleTitre), page));
    }

    /** Met à jour ON / OFF de la rubrique « Plein écran ». */
    private void majEtatPleinEcran() {
        if (etatPleinEcran != null) {
            etatPleinEcran.setText(Navigation.estPleinEcran() ? "ON" : "OFF");
        }
    }

    // ---------- Page d'une rubrique ----------

    /** Ouvre la page d'une rubrique à la place de la liste (avec « ‹ Retour »). */
    private void afficherPage(String titre, Supplier<JComponent> fabrique) {
        btnRetour.setVisible(true);
        enTete.setText(titre.toUpperCase(I18n.locale()));
        Navigation.ajusterLargeurPanneau(true);
        JComponent page;
        try {
            page = fabrique.get();
        } catch (RuntimeException e) {
            e.printStackTrace();
            page = OutilsPage.texte(I18n.t("adm.erreurPage"));
        }
        OutilsPage.Colonne contenu = new OutilsPage.Colonne(15);
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 26, 25, 26));
        JLabel grandTitre = new JLabel(titre);
        grandTitre.setName("pageTitle");
        grandTitre.setFont(Theme.police(Font.BOLD, 22));
        grandTitre.setForeground(Theme.ADMIN_TEXTE);
        contenu.ajouter(grandTitre);
        contenu.ajouter(page, true);
        // Après chaque clic sur un bouton de la page (Enregistrer, Supprimer…),
        // l'écran des fidèles derrière le panneau est mis à jour (EF-T04).
        ecouterBoutons(page);
        centre.removeAll();
        centre.add(defilement(contenu), BorderLayout.CENTER);
        OutilsPage.orienter(centre);
        centre.revalidate();
        centre.repaint();
        // Les textes longs passent à la ligne une fois la largeur connue : on recalcule la hauteur
        SwingUtilities.invokeLater(() -> {
            invaliderTout(contenu);
            contenu.revalidate();
            SwingUtilities.invokeLater(() -> {
                invaliderTout(contenu);
                contenu.revalidate();
            });
        });
    }

    /** Demande à Swing de recalculer la taille de tous les éléments (textes sur plusieurs lignes). */
    private static void invaliderTout(Container c) {
        c.invalidate();
        for (Component enfant : c.getComponents()) {
            if (enfant instanceof Container sous) {
                invaliderTout(sous);
            }
        }
    }

    /** Après chaque clic sur un bouton de la page, l'écran des fidèles est mis à jour. */
    private static void ecouterBoutons(Container c) {
        for (Component enfant : c.getComponents()) {
            if (enfant instanceof AbstractButton b) {
                b.addActionListener(e -> SwingUtilities.invokeLater(Navigation::rafraichirDisplay));
            }
            if (enfant instanceof Container sous) {
                ecouterBoutons(sous);
            }
        }
    }

    /** Met le contenu dans une zone avec barre de défilement. */
    private static JScrollPane defilement(JComponent contenu) {
        JScrollPane s = new JScrollPane(contenu);
        s.setBorder(null);
        s.getViewport().setBackground(Theme.ADMIN_FOND);
        s.setOpaque(false);
        s.getVerticalScrollBar().setUnitIncrement(24);
        s.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return s;
    }

    /** Panneau qui suit la largeur de la zone de défilement (jamais plus étroit qu'elle). */
    private static final class ColonnePleineLargeur extends JPanel implements javax.swing.Scrollable {
        ColonnePleineLargeur() {
            super(new BorderLayout());
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return r.height; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Une ligne de la liste : ◉  titre ........ › (en arabe : ‹ ........ titre ◉) */
    private static final class Rubrique extends JPanel {
        final JLabel etat = new JLabel();
        private boolean survol;

        Rubrique(String titre, String arabe, String nom, boolean afficheEtat, Runnable action) {
            super();
            setName(nom);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JLabel rond = new JLabel("◉");
            rond.setForeground(Theme.ADMIN_OR);
            rond.setFont(Theme.police(Font.PLAIN, 15));
            JLabel lTitre = new JLabel(titre);
            lTitre.setForeground(Theme.ADMIN_TEXTE);
            lTitre.setFont(Theme.police(Font.PLAIN, 16));
            if (afficheEtat) {
                etat.setForeground(Theme.ADMIN_OR);
                etat.setFont(Theme.police(Font.BOLD, 13));
            } else {
                // Flèche dessinée (pas un caractère) : elle pointe vers le bord de la ligne,
                // à droite en français, à gauche en arabe, sur tous les PC
                etat.setText("");
                etat.setIcon(new javax.swing.Icon() {
                    @Override
                    public void paintIcon(Component c, Graphics g, int x, int y) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(new Color(0x9aa1a8));
                        g2.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND,
                                java.awt.BasicStroke.JOIN_ROUND));
                        boolean versDroite = !I18n.droiteAGauche();
                        int a = versDroite ? x + 3 : x + 7;
                        int b = versDroite ? x + 7 : x + 3;
                        g2.drawLine(a, y + 2, b, y + 7);
                        g2.drawLine(b, y + 7, a, y + 12);
                        g2.dispose();
                    }

                    @Override
                    public int getIconWidth() {
                        return 10;
                    }

                    @Override
                    public int getIconHeight() {
                        return 14;
                    }
                });
            }
            // Placement à la main : ◉ et le titre au début de la ligne, l'état (› ou ON/OFF)
            // collé à l'autre bord. En arabe tout est inversé (titre à droite, ‹ à gauche),
            // et chaque élément est centré verticalement.
            setLayout(new java.awt.LayoutManager() {
                @Override public void addLayoutComponent(String n, Component c) { }
                @Override public void removeLayoutComponent(Component c) { }

                @Override
                public Dimension preferredLayoutSize(Container c) {
                    java.awt.Insets in = c.getInsets();
                    int h = Math.max(lTitre.getPreferredSize().height,
                            Math.max(rond.getPreferredSize().height, etat.getPreferredSize().height));
                    int w = rond.getPreferredSize().width + lTitre.getPreferredSize().width
                            + etat.getPreferredSize().width + 3 * 14;
                    return new Dimension(w + in.left + in.right, h + in.top + in.bottom);
                }

                @Override
                public Dimension minimumLayoutSize(Container c) {
                    return preferredLayoutSize(c);
                }

                @Override
                public void layoutContainer(Container c) {
                    java.awt.Insets in = c.getInsets();
                    int gauche = in.left;
                    int droite = c.getWidth() - in.right;
                    int milieu = in.top + (c.getHeight() - in.top - in.bottom) / 2;
                    boolean ltr = !I18n.droiteAGauche();
                    Dimension dr = rond.getPreferredSize();
                    Dimension dt = lTitre.getPreferredSize();
                    Dimension de = etat.getPreferredSize();
                    if (ltr) {
                        rond.setBounds(gauche, milieu - dr.height / 2, dr.width, dr.height);
                        lTitre.setBounds(gauche + dr.width + 14, milieu - dt.height / 2, dt.width, dt.height);
                        etat.setBounds(droite - de.width, milieu - de.height / 2, de.width, de.height);
                    } else {
                        rond.setBounds(droite - dr.width, milieu - dr.height / 2, dr.width, dr.height);
                        lTitre.setBounds(droite - dr.width - 14 - dt.width, milieu - dt.height / 2, dt.width, dt.height);
                        etat.setBounds(gauche, milieu - de.height / 2, de.width, de.height);
                    }
                }
            });
            add(rond);
            add(lTitre);
            add(etat);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { survol = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { survol = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { action.run(); }
            });
            putClientProperty("action", action);
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (survol) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.ADMIN_SURVOL);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
