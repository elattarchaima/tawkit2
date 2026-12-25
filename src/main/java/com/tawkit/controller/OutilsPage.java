package com.tawkit.controller;

import com.tawkit.util.I18n;
import com.tawkit.view.Theme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;

/** Petits outils communs aux pages du panneau d'administration (Swing). */
final class OutilsPage {

    static final Color VERT = new Color(0x1abc9c);
    static final Color ROUGE = new Color(0xc0392b);
    static final Color SUCCES = new Color(0x2ecc71);
    static final Color ERREUR = new Color(0xff7b72);

    private OutilsPage() {
    }

    // ---------- Mise en page ----------

    /** Colonne de composants les uns sous les autres (alignés à gauche, ou à droite en arabe). */
    static class Colonne extends JPanel implements Scrollable {
        private final int espace;

        Colonne(int espace) {
            this.espace = espace;
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
        }

        /** Ajoute un composant ; il ne grandit pas en hauteur (sauf les tableaux). */
        Colonne ajouter(JComponent c) {
            return ajouter(c, false);
        }

        Colonne ajouter(JComponent c, boolean extensible) {
            if (getComponentCount() > 0) {
                add(Box.createVerticalStrut(espace));
            }
            c.setAlignmentX(I18n.droiteAGauche() ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
            if (!extensible && !(c instanceof JTextArea)) {
                c.setMaximumSize(new Dimension(largeurMax(c), c.getPreferredSize().height));
            }
            add(c);
            return this;
        }

        private static int largeurMax(JComponent c) {
            if (c instanceof JTextField || c instanceof JButton) {
                return Math.max(c.getPreferredSize().width, 520);
            }
            return Integer.MAX_VALUE;
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return r.height - 40;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;   // la largeur suit le panneau : les textes longs passent à la ligne
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** Composants côte à côte. */
    static JPanel ligne(JComponent... composants) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0)) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        p.setOpaque(false);
        for (JComponent c : composants) {
            if (c instanceof javax.swing.JComboBox<?> liste) {
                // la liste est assez large pour son plus long choix
                liste.setPreferredSize(null);
                Dimension d = liste.getPreferredSize();
                liste.setPreferredSize(new Dimension(Math.max(200, d.width + 30), Math.max(32, d.height)));
            }
            p.add(c);
        }
        orienter(p);
        return p;
    }

    /** Applique le sens de lecture (de droite à gauche en arabe). */
    static void orienter(Component c) {
        c.applyComponentOrientation(I18n.droiteAGauche()
                ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT);
    }

    static JSeparator separateur() {
        JSeparator s = new JSeparator();
        s.setForeground(Theme.ADMIN_BORD);
        return s;
    }

    // ---------- Textes ----------

    static JLabel titre(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.police(Font.BOLD, 15));
        l.setForeground(Theme.ADMIN_TEXTE);
        return l;
    }

    static JLabel texte(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.police(Font.PLAIN, 14));
        l.setForeground(Theme.ADMIN_TEXTE);
        return l;
    }

    /** Explication en gris qui passe à la ligne. */
    static JTextArea note(String texte) {
        JTextArea t = zoneTexte(texte);
        t.setForeground(Theme.ADMIN_GRIS);
        t.setFont(Theme.police(Font.PLAIN, 12.5));
        return t;
    }

    static JTextArea zoneTexte(String texte) {
        JTextArea t = new JTextArea(texte);
        t.setUI(new javax.swing.plaf.basic.BasicTextAreaUI());   // fond transparent (sans le fond gris de Nimbus)
        t.setEditable(false);
        t.setFocusable(false);
        t.setLineWrap(true);
        t.setWrapStyleWord(true);
        t.setOpaque(false);
        t.setBorder(null);
        t.setForeground(Theme.ADMIN_TEXTE);
        t.setFont(Theme.police(Font.PLAIN, 14));
        orienter(t);
        return t;
    }

    /** Zone de message (vert = réussi, rouge = erreur). */
    static JTextArea message() {
        JTextArea t = zoneTexte("");
        t.setName("messageLabel");
        return t;
    }

    static void succes(JTextArea zone, String message) {
        zone.setForeground(SUCCES);
        zone.setText(message);
        rafraichirMiseEnPage(zone);
    }

    static void erreur(JTextArea zone, String message) {
        zone.setForeground(ERREUR);
        zone.setText(message);
        rafraichirMiseEnPage(zone);
    }

    private static void rafraichirMiseEnPage(JComponent c) {
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        c.revalidate();
        c.repaint();
    }

    // ---------- Boutons ----------

    /** Bouton arrondi peint par nous-mêmes (même aspect sur tous les systèmes). */
    static class Bouton extends JButton {
        private final Color fond;
        private final Color texte;
        private boolean survol;

        Bouton(String libelle, Color fond, Color texte) {
            super(libelle);
            this.fond = fond;
            this.texte = texte;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(texte);
            setFont(Theme.police(Font.BOLD, 14));
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { survol = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { survol = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = fond;
            if (!isEnabled()) {
                c = Theme.alpha(fond, 0.4);
            } else if (survol || getModel().isPressed()) {
                c = fond.brighter();
            }
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            if (fond.getAlpha() < 255 || fond.equals(Theme.ADMIN_BARRE)) {
                g2.setColor(Theme.ADMIN_BORD);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            g2.dispose();
            setForeground(isEnabled() ? texte : Theme.ADMIN_GRIS);
            super.paintComponent(g);
        }
    }

    static Bouton bouton(String libelle, ActionListener action) {
        Bouton b = new Bouton(libelle, new Color(0x3a4046), Theme.ADMIN_TEXTE);
        b.addActionListener(action);
        return b;
    }

    static Bouton boutonVert(String libelle, ActionListener action) {
        Bouton b = new Bouton(libelle, VERT, Color.WHITE);
        b.addActionListener(action);
        return b;
    }

    static Bouton boutonRouge(String libelle, ActionListener action) {
        Bouton b = new Bouton(libelle, ROUGE, Color.WHITE);
        b.addActionListener(action);
        return b;
    }

    static Bouton boutonOr(String libelle, ActionListener action) {
        Bouton b = new Bouton(libelle, Theme.ADMIN_OR, Theme.ADMIN_FOND);
        b.addActionListener(action);
        return b;
    }

    /** Bouton sans fond (✕, ‹ Retour…). */
    static JButton lien(String libelle, Color couleur, float taille) {
        JButton b = new JButton(libelle);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setFocusable(false);
        b.setForeground(couleur);
        b.setFont(Theme.police(Font.PLAIN, taille));
        b.setMargin(new Insets(2, 6, 2, 6));
        b.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return b;
    }

    // ---------- Champs ----------

    /** Champ de texte avec un texte d'aide gris quand il est vide. */
    static class Champ extends JTextField {
        private final String aide;

        Champ(String aide, int colonnes) {
            super(colonnes);
            setFont(Theme.police(Font.PLAIN, 14));
            this.aide = aide == null ? "" : aide;
            orienter(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            dessinerAide(this, g, aide, getText().isEmpty());
        }
    }

    static class ChampMdp extends JPasswordField {
        private final String aide;

        ChampMdp(String aide, int colonnes) {
            super(colonnes);
            setFont(Theme.police(Font.PLAIN, 14));
            this.aide = aide == null ? "" : aide;
            orienter(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            dessinerAide(this, g, aide, getPassword().length == 0);
        }
    }

    private static void dessinerAide(JTextField champ, Graphics g, String aide, boolean vide) {
        if (!vide || aide.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(new Color(0x7d848b));
        g2.setFont(champ.getFont());
        Insets in = champ.getInsets();
        int y = (champ.getHeight() + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2;
        int largeur = g2.getFontMetrics().stringWidth(aide);
        int x = champ.getComponentOrientation().isLeftToRight() ? in.left + 2 : champ.getWidth() - in.right - 2 - largeur;
        g2.drawString(aide, x, y);
        g2.dispose();
    }

    static JCheckBox caseACocher(String libelle) {
        JCheckBox c = new JCheckBox(libelle);
        c.setFont(Theme.police(Font.PLAIN, 14));
        c.setOpaque(false);
        c.setForeground(Theme.ADMIN_TEXTE);
        orienter(c);
        return c;
    }

    static JRadioButton choix(String libelle) {
        JRadioButton r = new JRadioButton(libelle);
        r.setFont(Theme.police(Font.PLAIN, 14));
        r.setOpaque(false);
        r.setForeground(Theme.ADMIN_TEXTE);
        orienter(r);
        return r;
    }

    static JSpinner spinner(int min, int max, int valeur) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(Math.max(min, Math.min(max, valeur)), min, max, 1));
        s.setPreferredSize(new Dimension(84, s.getPreferredSize().height));
        return s;
    }

    /** Valeur d'un spinner, en tenant compte d'un nombre tapé au clavier. */
    static int valeur(JSpinner s) {
        try {
            s.commitEdit();
        } catch (java.text.ParseException ignored) {
            // valeur tapée invalide : on garde la dernière valeur correcte
        }
        return (Integer) s.getValue();
    }

    // ---------- Boîtes de dialogue ----------

    static boolean confirmer(Component parent, String question) {
        Object[] boutons = {I18n.t("m.oui"), I18n.t("m.non")};
        int r = JOptionPane.showOptionDialog(SwingUtilities.getWindowAncestor(parent), question, "Tawkit Desktop",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, null, boutons, boutons[1]);
        return r == 0;
    }

    static void information(Component parent, String texte) {
        JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(parent), texte, "Tawkit Desktop",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // ---------- Ville (liste) ----------

    /** Liste des villes du Maroc ; on peut aussi taper une autre ville. */
    static javax.swing.JComboBox<Object> listeVilles() {
        javax.swing.JComboBox<Object> liste = new javax.swing.JComboBox<>();
        liste.addItem("");
        for (com.tawkit.util.Villes.Ville v : com.tawkit.util.Villes.toutes()) {
            liste.addItem(v);
        }
        liste.setEditable(true);
        liste.setMaximumRowCount(16);
        liste.setFont(Theme.police(Font.PLAIN, 14));
        orienter(liste);
        return liste;
    }

    /** Ville choisie ou tapée (nom français pour une ville de la liste). */
    static String ville(javax.swing.JComboBox<Object> liste) {
        Object choix = liste.isEditable() ? liste.getEditor().getItem() : liste.getSelectedItem();
        if (choix instanceof com.tawkit.util.Villes.Ville v) {
            return v.nom();
        }
        String texte = choix == null ? "" : choix.toString().trim();
        com.tawkit.util.Villes.Ville connue = com.tawkit.util.Villes.chercher(texte);
        return connue != null ? connue.nom() : texte;
    }

    static void choisirVille(javax.swing.JComboBox<Object> liste, String nom) {
        com.tawkit.util.Villes.Ville v = com.tawkit.util.Villes.chercher(nom);
        liste.setSelectedItem(v != null ? v : nom == null ? "" : nom);
    }

    // ---------- Mot de passe avec un œil ----------

    /** Champ mot de passe + bouton 👁 pour afficher ou masquer ce qui est tapé. */
    static JComponent avecOeil(JPasswordField champ) {
        char masque = champ.getEchoChar();
        final int place = 34;   // largeur réservée à l'œil, à l'intérieur du champ
        JButton oeil = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean visible = champ.getEchoChar() == 0;
                g2.setColor(getModel().isRollover() ? Theme.ADMIN_OR : Theme.ADMIN_GRIS);
                g2.setStroke(new BasicStroke(1.8f));
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                java.awt.geom.Path2D contour = new java.awt.geom.Path2D.Double();
                contour.moveTo(cx - 10, cy);
                contour.quadTo(cx, cy - 10, cx + 10, cy);
                contour.quadTo(cx, cy + 10, cx - 10, cy);
                g2.draw(contour);
                g2.fillOval(cx - 3, cy - 3, 6, 6);
                if (!visible) {
                    g2.drawLine(cx - 9, cy + 7, cx + 9, cy - 7);   // œil barré : mot de passe masqué
                }
                g2.dispose();
            }
        };
        oeil.setName(champ.getName() == null ? "oeil" : "oeil_" + champ.getName());
        oeil.setToolTipText(I18n.t("lg.oeil"));
        oeil.setFocusable(false);
        oeil.setContentAreaFilled(false);
        oeil.setBorderPainted(false);
        oeil.setRolloverEnabled(true);
        oeil.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        oeil.setPreferredSize(new Dimension(36, 30));
        oeil.addActionListener(e -> {
            champ.setEchoChar(champ.getEchoChar() == 0 ? (masque == 0 ? '•' : masque) : (char) 0);
            oeil.repaint();
            champ.requestFocusInWindow();
        });
        // L'œil est DANS le champ (à droite, ou à gauche en arabe) : le champ garde
        // exactement la même largeur et la même position que les autres champs.
        champ.setBorder(BorderFactory.createCompoundBorder(champ.getBorder(), new javax.swing.border.AbstractBorder() {
            @Override
            public Insets getBorderInsets(Component c) {
                return c.getComponentOrientation().isLeftToRight()
                        ? new Insets(0, 0, 0, place) : new Insets(0, place, 0, 0);
            }
        }));
        champ.setLayout(new java.awt.LayoutManager() {
            @Override
            public void addLayoutComponent(String nom, Component c) {
            }

            @Override
            public void removeLayoutComponent(Component c) {
            }

            @Override
            public Dimension preferredLayoutSize(java.awt.Container c) {
                return c.getSize();
            }

            @Override
            public Dimension minimumLayoutSize(java.awt.Container c) {
                return new Dimension(0, 0);
            }

            @Override
            public void layoutContainer(java.awt.Container c) {
                int h = c.getHeight();
                int x = c.getComponentOrientation().isLeftToRight() ? c.getWidth() - place - 4 : 4;
                oeil.setBounds(x, 0, place, h);
            }
        });
        champ.add(oeil);
        champ.addPropertyChangeListener("componentOrientation", e -> champ.revalidate());
        return champ;
    }

    /** La question secrète, la même pour tous : « Le prénom d'une personne qui vous est chère ». */
    static String question() {
        return I18n.t("rc.q1");
    }
}
