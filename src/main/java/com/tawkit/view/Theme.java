package com.tawkit.view;

import com.tawkit.model.DisplaySettings;
import java.awt.Color;
import java.awt.Font;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.ColorUIResource;

/** Couleurs de l'écran des fidèles et thème sombre (Swing) du panneau d'administration. */
public final class Theme {

    public static final Color DARK_GREEN = new Color(0x0B3D2E);
    public static final Color EMERALD    = new Color(0x145A46);
    public static final Color GOLD       = new Color(0xF5C542);
    public static final Color CREAM      = new Color(0xF5F1E8);
    public static final Color WHITE      = Color.WHITE;

    /** Couleurs du panneau d'administration (sombre, comme Tawkit). */
    public static final Color ADMIN_FOND   = new Color(0x1b1e21);
    public static final Color ADMIN_BARRE  = new Color(0x24282c);
    public static final Color ADMIN_BORD   = new Color(0x33383d);
    public static final Color ADMIN_SURVOL = new Color(0x2a2f34);
    public static final Color ADMIN_TEXTE  = new Color(0xf1f1f1);
    public static final Color ADMIN_GRIS   = new Color(0x9aa0a6);
    public static final Color ADMIN_OR     = new Color(0xe6c35c);

    /** Police « Dialog » : elle contient les lettres arabes sous Windows, macOS et Linux. */
    public static final String POLICE = Font.DIALOG;

    private Theme() {
    }

    public static Font police(int style, double taille) {
        return new Font(POLICE, style, (int) Math.round(Math.max(9, taille)));
    }

    /** Analyse une couleur #RRGGBB ou retourne la couleur par défaut si invalide. */
    public static Color parseColor(String hex, Color fallback) {
        if (hex == null || !hex.trim().matches("^#[0-9A-Fa-f]{6}$")) {
            return fallback;
        }
        return new Color(Integer.parseInt(hex.trim().substring(1), 16));
    }

    /** Formate une couleur en chaîne #RRGGBB. */
    public static String toHex(Color c) {
        Color safe = c == null ? WHITE : c;
        return String.format("#%02X%02X%02X", safe.getRed(), safe.getGreen(), safe.getBlue());
    }

    /** Même couleur avec une transparence (alpha entre 0 et 1). */
    public static Color alpha(Color c, double alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.round(Math.max(0, Math.min(1, alpha)) * 255));
    }

    /** Fond semi-transparent des cartes et du bandeau selon le thème. */
    public static Color surface(DisplaySettings settings) {
        boolean clair = settings != null && "CLAIR".equalsIgnoreCase(settings.getTheme());
        return clair ? new Color(0, 0, 0, 20) : new Color(255, 255, 255, 26);
    }

    /**
     * Thème sombre de toute l'application (Nimbus) : à partir de ces quelques couleurs,
     * Swing calcule celles des champs, listes, tableaux, cases à cocher et boîtes de dialogue.
     */
    public static void installerThemeSombre() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            System.err.println("Thème Nimbus indisponible : " + e.getMessage());
        }
        UIManager.put("control", new ColorUIResource(ADMIN_FOND));
        UIManager.put("info", new ColorUIResource(ADMIN_BARRE));
        UIManager.put("nimbusBase", new ColorUIResource(new Color(0x2b3035)));
        UIManager.put("nimbusBlueGrey", new ColorUIResource(new Color(0x3a4046)));
        UIManager.put("nimbusLightBackground", new ColorUIResource(ADMIN_BARRE));
        UIManager.put("nimbusFocus", new ColorUIResource(ADMIN_OR));
        UIManager.put("nimbusSelectionBackground", new ColorUIResource(new Color(0x8a6d12)));
        UIManager.put("nimbusSelectedText", new ColorUIResource(Color.WHITE));
        UIManager.put("nimbusDisabledText", new ColorUIResource(new Color(0x6c737a)));
        UIManager.put("nimbusAlertYellow", new ColorUIResource(ADMIN_OR));
        UIManager.put("nimbusOrange", new ColorUIResource(ADMIN_OR));
        UIManager.put("nimbusGreen", new ColorUIResource(new Color(0x1abc9c)));
        UIManager.put("nimbusRed", new ColorUIResource(new Color(0xc0392b)));
        UIManager.put("text", new ColorUIResource(ADMIN_TEXTE));
        UIManager.put("textForeground", new ColorUIResource(ADMIN_TEXTE));
        UIManager.put("textBackground", new ColorUIResource(ADMIN_BARRE));
        UIManager.put("Table.alternateRowColor", new ColorUIResource(new Color(0x282d31)));
        UIManager.put("Table.gridColor", new ColorUIResource(ADMIN_BORD));
        UIManager.getLookAndFeelDefaults().put("defaultFont", new FontUIResource(police(Font.PLAIN, 14)));
        UIManager.put("OptionPane.yesButtonText", com.tawkit.util.I18n.t("m.oui"));
        UIManager.put("OptionPane.noButtonText", com.tawkit.util.I18n.t("m.non"));
    }
}
