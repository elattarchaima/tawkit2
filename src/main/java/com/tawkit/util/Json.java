package com.tawkit.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Petit lecteur JSON (sans bibliothèque) pour la réponse de l'API des horaires.
 * Résultat : Map (objet), List (tableau), String, Double, Boolean ou null.
 */
public final class Json {

    private final String texte;
    private int pos;

    private Json(String texte) {
        this.texte = texte;
    }

    /** Lit un texte JSON ; IllegalArgumentException s'il est invalide. */
    public static Object lire(String texte) {
        if (texte == null) {
            throw new IllegalArgumentException("JSON vide");
        }
        Json j = new Json(texte);
        Object v = j.valeur();
        j.espaces();
        if (j.pos != texte.length()) {
            throw new IllegalArgumentException("JSON : caractères en trop à la position " + j.pos);
        }
        return v;
    }

    /** Raccourci : objet JSON (Map) ou erreur. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> objet(Object v) {
        if (v instanceof Map<?, ?> m) {
            return (Map<String, Object>) m;
        }
        throw new IllegalArgumentException("JSON : objet attendu");
    }

    /** Raccourci : tableau JSON (List) ou erreur. */
    @SuppressWarnings("unchecked")
    public static List<Object> tableau(Object v) {
        if (v instanceof List<?> l) {
            return (List<Object>) l;
        }
        throw new IllegalArgumentException("JSON : tableau attendu");
    }

    private Object valeur() {
        espaces();
        if (pos >= texte.length()) {
            throw erreur("fin inattendue");
        }
        char c = texte.charAt(pos);
        switch (c) {
            case '{':
                return lireObjet();
            case '[':
                return lireTableau();
            case '"':
                return lireChaine();
            case 't':
                return mot("true", Boolean.TRUE);
            case 'f':
                return mot("false", Boolean.FALSE);
            case 'n':
                return mot("null", null);
            default:
                return lireNombre();
        }
    }

    private Map<String, Object> lireObjet() {
        Map<String, Object> m = new LinkedHashMap<>();
        pos++;   // {
        espaces();
        if (suivant('}')) {
            return m;
        }
        do {
            espaces();
            if (pos >= texte.length() || texte.charAt(pos) != '"') {
                throw erreur("nom attendu");
            }
            String cle = lireChaine();
            espaces();
            if (!suivant(':')) {
                throw erreur("« : » attendu");
            }
            m.put(cle, valeur());
            espaces();
        } while (suivant(','));
        if (!suivant('}')) {
            throw erreur("« } » attendu");
        }
        return m;
    }

    private List<Object> lireTableau() {
        List<Object> l = new ArrayList<>();
        pos++;   // [
        espaces();
        if (suivant(']')) {
            return l;
        }
        do {
            l.add(valeur());
            espaces();
        } while (suivant(','));
        if (!suivant(']')) {
            throw erreur("« ] » attendu");
        }
        return l;
    }

    private String lireChaine() {
        StringBuilder sb = new StringBuilder();
        pos++;   // "
        while (pos < texte.length()) {
            char c = texte.charAt(pos++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\') {
                if (pos >= texte.length()) {
                    break;
                }
                char e = texte.charAt(pos++);
                switch (e) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case 'r' -> sb.append('\r');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'u' -> {
                        if (pos + 4 > texte.length()) {
                            throw erreur("\\u incomplet");
                        }
                        sb.append((char) Integer.parseInt(texte.substring(pos, pos + 4), 16));
                        pos += 4;
                    }
                    default -> sb.append(e);   // \" \\ \/
                }
            } else {
                sb.append(c);
            }
        }
        throw erreur("chaîne non fermée");
    }

    private Double lireNombre() {
        int debut = pos;
        while (pos < texte.length() && "+-0123456789.eE".indexOf(texte.charAt(pos)) >= 0) {
            pos++;
        }
        if (debut == pos) {
            throw erreur("valeur attendue");
        }
        try {
            return Double.valueOf(texte.substring(debut, pos));
        } catch (NumberFormatException e) {
            throw erreur("nombre invalide");
        }
    }

    private Object mot(String mot, Object valeur) {
        if (!texte.startsWith(mot, pos)) {
            throw erreur("valeur inconnue");
        }
        pos += mot.length();
        return valeur;
    }

    private boolean suivant(char c) {
        if (pos < texte.length() && texte.charAt(pos) == c) {
            pos++;
            return true;
        }
        return false;
    }

    private void espaces() {
        while (pos < texte.length() && Character.isWhitespace(texte.charAt(pos))) {
            pos++;
        }
    }

    private IllegalArgumentException erreur(String quoi) {
        return new IllegalArgumentException("JSON : " + quoi + " (position " + pos + ")");
    }
}
