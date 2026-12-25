package com.tawkit.util;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

public final class HijriDateHelper {

    private static final String[] MOIS_HIJRI = {
            "Mouharram", "Safar", "Rabi al-awwal", "Rabi al-thani",
            "Joumada al-oula", "Joumada al-akhirah", "Rajab", "Chaabane",
            "Ramadan", "Chawwal", "Dhou al-qi'da", "Dhou al-hijja"
    };

    private HijriDateHelper() {
    }

    /** Convertit une date grégorienne en date hijri formatée en français. */
    public static String toHijriDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("La date grégorienne ne peut pas être nulle.");
        }

        final HijrahDate hijriDate;
        try {
            hijriDate = HijrahDate.from(date);
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException(
                    "La date est hors de la plage prise en charge par le calendrier hijri : " + date,
                    exception);
        }

        int jour = hijriDate.get(ChronoField.DAY_OF_MONTH);
        int mois = hijriDate.get(ChronoField.MONTH_OF_YEAR);
        int annee = hijriDate.get(ChronoField.YEAR_OF_ERA);

        return jour + " " + MOIS_HIJRI[mois - 1] + " " + annee;
    }
}
