package com.tawkit.util;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Villes du Maroc avec leurs coordonnées, pour le calcul automatique des horaires. */
public final class Villes {

    /**
     * Une ville : nom (français), nom arabe (pour les villes ajoutées par l'administrateur),
     * latitude, longitude, et « ajoutee » = vrai si elle a été ajoutée dans l'application.
     */
    public record Ville(String nom, String nomArabe, double latitude, double longitude, boolean ajoutee) {

        /** Ville fournie avec l'application (nom arabe connu par ArabicDateHelper). */
        public Ville(String nom, double latitude, double longitude) {
            this(nom, null, latitude, longitude, false);
        }

        /** Nom en arabe : celui saisi pour une ville ajoutée, sinon la traduction connue. */
        public String arabe() {
            return nomArabe != null && !nomArabe.isBlank() ? nomArabe.trim() : ArabicDateHelper.ville(nom);
        }

        /** Nom affiché : en arabe si l'application est en arabe. */
        @Override
        public String toString() {
            return I18n.droiteAGauche() ? arabe() : nom;
        }
    }

    /** Lecture des villes ajoutées (fournie au démarrage par VilleDAO ; vide dans les tests). */
    private static Supplier<List<Ville>> chargeur = List::of;
    private static volatile List<Ville> ajoutees;

    public static final List<Ville> MAROC = List.of(
            new Ville("Agadir", 30.4278, -9.5981),
            new Ville("Al Hoceima", 35.2517, -3.9372),
            new Ville("Azilal", 31.9600, -6.5700),
            new Ville("Beni Mellal", 32.3373, -6.3498),
            new Ville("Berkane", 34.9200, -2.3200),
            new Ville("Berrechid", 33.2650, -7.5870),
            new Ville("Casablanca", 33.5731, -7.5898),
            new Ville("Chefchaouen", 35.1688, -5.2636),
            new Ville("Dakhla", 23.6848, -15.9580),
            new Ville("El Jadida", 33.2316, -8.5007),
            new Ville("Errachidia", 31.9314, -4.4246),
            new Ville("Essaouira", 31.5085, -9.7595),
            new Ville("Fes", 34.0331, -5.0003),
            new Ville("Fquih Ben Salah", 32.5000, -6.6900),
            new Ville("Guelmim", 28.9870, -10.0574),
            new Ville("Guercif", 34.2257, -3.3536),
            new Ville("Ifrane", 33.5228, -5.1106),
            new Ville("Kenitra", 34.2610, -6.5802),
            new Ville("Khemisset", 33.8240, -6.0660),
            new Ville("Khouribga", 32.8811, -6.9063),
            new Ville("Ksar El Kebir", 35.0017, -5.9050),
            new Ville("Laayoune", 27.1253, -13.1625),
            new Ville("Larache", 35.1932, -6.1557),
            new Ville("Marrakech", 31.6295, -7.9811),
            new Ville("Meknes", 33.8935, -5.5473),
            new Ville("Midelt", 32.6852, -4.7451),
            new Ville("Mohammedia", 33.6866, -7.3830),
            new Ville("Nador", 35.1681, -2.9335),
            new Ville("Ouarzazate", 30.9189, -6.8934),
            new Ville("Oujda", 34.6814, -1.9086),
            new Ville("Rabat", 34.0209, -6.8416),
            new Ville("Safi", 32.2994, -9.2372),
            new Ville("Sale", 34.0531, -6.7985),
            new Ville("Sefrou", 33.8300, -4.8300),
            new Ville("Settat", 33.0010, -7.6166),
            new Ville("Sidi Kacem", 34.2260, -5.7070),
            new Ville("Sidi Slimane", 34.2600, -5.9200),
            new Ville("Smara", 26.7384, -11.6719),
            new Ville("Tan-Tan", 28.4380, -11.1030),
            new Ville("Tanger", 35.7595, -5.8340),
            new Ville("Taourirt", 34.4073, -2.8973),
            new Ville("Taroudant", 30.4703, -8.8770),
            new Ville("Taza", 34.2100, -4.0100),
            new Ville("Temara", 33.9287, -6.9063),
            new Ville("Tetouan", 35.5889, -5.3626),
            new Ville("Tinghir", 31.5147, -5.5328),
            new Ville("Tiznit", 29.6974, -9.7316),
            new Ville("Youssoufia", 32.2460, -8.5290),
            new Ville("Zagora", 30.3324, -5.8384));

    private static final List<String[]> AUTRES_NOMS = List.of(
            new String[] {"fez", "Fes"}, new String[] {"tangier", "Tanger"}, new String[] {"tangiers", "Tanger"},
            new String[] {"marrakesh", "Marrakech"}, new String[] {"hoceima", "Al Hoceima"},
            new String[] {"el hoceima", "Al Hoceima"}, new String[] {"alhoceima", "Al Hoceima"},
            new String[] {"dar el beida", "Casablanca"}, new String[] {"casa", "Casablanca"},
            new String[] {"tantan", "Tan-Tan"}, new String[] {"el aaiun", "Laayoune"},
            new String[] {"laayoun", "Laayoune"}, new String[] {"tetuan", "Tetouan"});

    private Villes() {
    }

    /** Branche la lecture des villes ajoutées (appelé une fois au démarrage). */
    public static void definirChargeur(Supplier<List<Ville>> lecture) {
        chargeur = lecture == null ? List::of : lecture;
        oublier();
    }

    /** À appeler après un ajout, une suppression ou une restauration : la liste sera relue. */
    public static void oublier() {
        ajoutees = null;
    }

    /** Villes ajoutées par l'administrateur. */
    public static List<Ville> ajoutees() {
        List<Ville> l = ajoutees;
        if (l == null) {
            try {
                l = List.copyOf(chargeur.get());
            } catch (RuntimeException e) {
                l = List.of();
            }
            ajoutees = l;
        }
        return l;
    }

    /** Toutes les villes proposées : celles du Maroc fournies, puis celles ajoutées. */
    public static List<Ville> toutes() {
        List<Ville> l = new ArrayList<>(MAROC);
        l.addAll(ajoutees());
        return l;
    }

    /** Limite les détections et coordonnées personnalisées à l'étendue du territoire marocain. */
    public static boolean auMaroc(double latitude, double longitude) {
        return latitude >= 21.0 && latitude <= 36.5
                && longitude >= -17.5 && longitude <= -0.5;
    }

    /** Nom arabe d'une ville (ville ajoutée ou connue), sinon le nom tel quel. */
    public static String nomArabe(String nom) {
        Ville v = chercher(nom);
        return v != null ? v.arabe() : ArabicDateHelper.ville(nom);
    }

    /** Cherche une ville par son nom (sans tenir compte des accents, majuscules et tirets). Null si inconnue. */
    public static Ville chercher(String nom) {
        if (nom == null || nom.isBlank()) {
            return null;
        }
        String cle = normaliser(nom);
        for (Ville v : toutes()) {
            if (normaliser(v.nom()).equals(cle)) {
                return v;
            }
        }
        for (String[] autre : AUTRES_NOMS) {
            if (autre[0].equals(cle)) {
                return chercher(autre[1]);
            }
        }
        // nom arabe saisi (ex. « الرباط »)
        for (Ville v : toutes()) {
            if (v.arabe().equals(nom.trim())) {
                return v;
            }
        }
        return null;
    }

    static String normaliser(String s) {
        return Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replace('-', ' ')
                .replaceAll("\\s+", " ");
    }
}
