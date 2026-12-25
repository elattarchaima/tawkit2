package com.tawkit.util;

import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Langue de l'application (EF-A34) : français (par défaut), arabe ou anglais.
 * Les textes sont dans src/main/resources/i18n/messages*.properties (UTF-8).
 * Le code Java lit un texte avec I18n.t("clé").
 */
public final class I18n {

    /** Codes enregistrés dans app_settings.language. */
    public static final List<String> LANGUES = List.of("ar", "fr", "en");

    private static final ResourceBundle.Control SANS_REPLI =
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

    private static String langue = "fr";
    private static ResourceBundle textes = charger("fr");

    private I18n() {
    }

    /** Change la langue ; un code inconnu donne le français. */
    public static synchronized void setLangue(String code) {
        String c = code == null ? "fr" : code.trim().toLowerCase(Locale.ROOT);
        langue = LANGUES.contains(c) ? c : "fr";
        textes = charger(langue);
    }

    public static String langue() {
        return langue;
    }

    /** Vrai pour l'arabe : l'interface se lit de droite à gauche. */
    public static boolean droiteAGauche() {
        return "ar".equals(langue);
    }

    public static Locale locale() {
        return switch (langue) {
            case "ar" -> Locale.forLanguageTag("ar-MA");
            case "en" -> Locale.ENGLISH;
            default -> Locale.FRENCH;
        };
    }

    /** Fichier de traduction de la langue actuelle. */
    public static ResourceBundle textes() {
        return textes;
    }

    /**
     * Texte traduit. Les paramètres remplacent {0}, {1}… (sans MessageFormat,
     * pour que les apostrophes françaises restent telles quelles). Clé absente : la clé elle-même.
     */
    public static String t(String cle, Object... parametres) {
        String texte;
        try {
            texte = textes.getString(cle);
        } catch (MissingResourceException e) {
            texte = cle;
        }
        for (int i = 0; i < parametres.length; i++) {
            texte = texte.replace("{" + i + "}", String.valueOf(parametres[i]));
        }
        return texte;
    }

    private static ResourceBundle charger(String code) {
        Locale l = "fr".equals(code) ? Locale.ROOT : Locale.forLanguageTag(code);
        return ResourceBundle.getBundle("i18n.messages", l, SANS_REPLI);
    }
}
