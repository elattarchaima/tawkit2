package com.tawkit.controller;

import com.tawkit.view.Theme;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Page « À propos », comme celle de Tawkit. */
public class AproposController extends JPanel {

    public AproposController() {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        add(Box.createVerticalStrut(30));
        ajouter("TAWKIT DESKTOP 1.0", 26, new Color(0xb7b0a2), Font.PLAIN);
        add(Box.createVerticalStrut(40));
        ajouter("برنامج مجاني", 20, Theme.ADMIN_TEXTE, Font.BOLD);
        add(Box.createVerticalStrut(14));
        ajouter("هذا التطبيق وقف لبيوت الله ولا يجوز بيعه", 20, Theme.ADMIN_TEXTE, Font.BOLD);
        add(Box.createVerticalStrut(14));
        ajouter("This application is 100% freeware !", 18, Theme.ADMIN_TEXTE, Font.PLAIN);
    }

    private void ajouter(String texte, int taille, Color couleur, int style) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.police(style, taille));
        l.setForeground(couleur);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        add(l);
    }
}
