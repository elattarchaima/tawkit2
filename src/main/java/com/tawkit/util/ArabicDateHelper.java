package com.tawkit.util;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;
import java.util.Locale;
import java.util.Map;

/**
 * Dates et noms de villes en arabe pour l'écran des fidèles.
 * Les mois grégoriens utilisent les noms en usage au Maroc (يناير … دجنبر).
 */
public final class ArabicDateHelper {

    private static final String[] JOURS = {
            "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"
    };

    private static final String[] MOIS_GREGORIENS = {
            "يناير", "فبراير", "مارس", "أبريل", "ماي", "يونيو",
            "يوليوز", "غشت", "شتنبر", "أكتوبر", "نونبر", "دجنبر"
    };

    private static final String[] MOIS_HEGIRIENS = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };

    /** Principales villes du Maroc : nom saisi (sans accents, en minuscules) vers nom arabe. */
    private static final Map<String, String> VILLES = Map.ofEntries(
            Map.entry("rabat", "الرباط"),
            Map.entry("sale", "سلا"),
            Map.entry("casablanca", "الدار البيضاء"),
            Map.entry("dar el beida", "الدار البيضاء"),
            Map.entry("mohammedia", "المحمدية"),
            Map.entry("kenitra", "القنيطرة"),
            Map.entry("temara", "تمارة"),
            Map.entry("fes", "فاس"),
            Map.entry("fez", "فاس"),
            Map.entry("meknes", "مكناس"),
            Map.entry("marrakech", "مراكش"),
            Map.entry("marrakesh", "مراكش"),
            Map.entry("tanger", "طنجة"),
            Map.entry("tangier", "طنجة"),
            Map.entry("tetouan", "تطوان"),
            Map.entry("al hoceima", "الحسيمة"),
            Map.entry("al-hoceima", "الحسيمة"),
            Map.entry("alhoceima", "الحسيمة"),
            Map.entry("hoceima", "الحسيمة"),
            Map.entry("el hoceima", "الحسيمة"),
            Map.entry("nador", "الناظور"),
            Map.entry("oujda", "وجدة"),
            Map.entry("taza", "تازة"),
            Map.entry("agadir", "أكادير"),
            Map.entry("essaouira", "الصويرة"),
            Map.entry("safi", "آسفي"),
            Map.entry("el jadida", "الجديدة"),
            Map.entry("beni mellal", "بني ملال"),
            Map.entry("khouribga", "خريبكة"),
            Map.entry("settat", "سطات"),
            Map.entry("errachidia", "الرشيدية"),
            Map.entry("ouarzazate", "ورزازات"),
            Map.entry("laayoune", "العيون"),
            Map.entry("dakhla", "الداخلة"),
            Map.entry("guelmim", "كلميم"),
            Map.entry("tiznit", "تيزنيت"),
            Map.entry("larache", "العرائش"),
            Map.entry("ksar el kebir", "القصر الكبير"),
            Map.entry("chefchaouen", "شفشاون"),
            Map.entry("ifrane", "إفران"),
            Map.entry("khemisset", "الخميسات"),
            Map.entry("berkane", "بركان")
    );

    private ArabicDateHelper() {
    }

    /** Ex. : « الإثنين 7 دجنبر 2026 م » (jour et/ou date selon les réglages). */
    public static String gregorien(LocalDate date, boolean avecJour, boolean avecDate) {
        if (date == null || (!avecJour && !avecDate)) {
            return "";
        }
        String jour = JOURS[date.getDayOfWeek().getValue() - 1];
        if (!avecDate) {
            return jour;
        }
        String texte = date.getDayOfMonth() + " " + MOIS_GREGORIENS[date.getMonthValue() - 1]
                + " " + date.getYear() + " م";
        return avecJour ? jour + " " + texte : texte;
    }

    /** Ex. : « 27 جمادى الآخرة 1448 هـ », ou "" si la date est hors du calendrier hégirien. */
    public static String hegirien(LocalDate date) {
        if (date == null) {
            return "";
        }
        try {
            HijrahDate h = HijrahDate.from(date);
            return h.get(ChronoField.DAY_OF_MONTH) + " " + MOIS_HEGIRIENS[h.get(ChronoField.MONTH_OF_YEAR) - 1]
                    + " " + h.get(ChronoField.YEAR_OF_ERA) + " هـ";
        } catch (DateTimeException e) {
            return "";
        }
    }

    /** Ligne complète en arabe : date grégorienne puis date hégirienne, séparées par « • ». */
    public static String ligne(LocalDate dateGregorienne, LocalDate dateHegirienne,
                               boolean avecJour, boolean avecDate, boolean avecHegirien) {
        String g = gregorien(dateGregorienne, avecJour, avecDate);
        String h = avecHegirien ? hegirien(dateHegirienne) : "";
        if (!g.isEmpty() && !h.isEmpty()) {
            return g + "  •  " + h;
        }
        return g.isEmpty() ? h : g;
    }

    /** Nom arabe d'une ville marocaine connue ; sinon le nom tel qu'il a été saisi. */
    public static String ville(String nomSaisi) {
        if (nomSaisi == null || nomSaisi.isBlank()) {
            return "";
        }
        String cle = Normalizer.normalize(nomSaisi.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
        return VILLES.getOrDefault(cle, nomSaisi.trim());
    }
}
