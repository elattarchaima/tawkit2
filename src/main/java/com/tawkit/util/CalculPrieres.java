package com.tawkit.util;

import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Calcul astronomique des horaires de prière (sans Internet), à partir de la latitude,
 * de la longitude et du fuseau horaire de l'ordinateur. Algorithme classique de
 * PrayTimes.org : position du soleil (déclinaison, équation du temps), puis heure à laquelle
 * le soleil atteint l'angle voulu sous l'horizon.
 */
public final class CalculPrieres {

    /** Méthodes de calcul : angle du Fajr, angle (ou minutes) de l'Icha, précautions. */
    public enum Methode {
        /** Maroc (ministère des Habous) : Fajr 19°, Icha 17° ; Dohr et Maghrib + 5 min de précaution. */
        MAROC(19, 17, 0, 5, 5),
        /** Ligue islamique mondiale. */
        LIGUE_MONDIALE(18, 17, 0, 0, 0),
        /** Autorité générale égyptienne. */
        EGYPTE(19.5, 17.5, 0, 0, 0),
        /** Oumm al-Qoura (La Mecque) : Icha 90 minutes après le Maghrib. */
        OUMM_AL_QOURA(18.5, 0, 90, 0, 0),
        /** Amérique du Nord (ISNA). */
        ISNA(15, 15, 0, 0, 0),
        /** France (UOIF). */
        FRANCE(12, 12, 0, 0, 0),
        /** Université des sciences islamiques de Karachi. */
        KARACHI(18, 18, 0, 0, 0);

        final double angleFajr;
        final double angleIcha;
        final int minutesIcha;
        final int precautionDohr;
        final int precautionMaghrib;

        Methode(double angleFajr, double angleIcha, int minutesIcha, int precautionDohr, int precautionMaghrib) {
            this.angleFajr = angleFajr;
            this.angleIcha = angleIcha;
            this.minutesIcha = minutesIcha;
            this.precautionDohr = precautionDohr;
            this.precautionMaghrib = precautionMaghrib;
        }

        /**
         * Réglages de la méthode pour l'API Aladhan (méthode 99, « personnalisée ») :
         * « angle Fajr,null,angle Icha » ou « angle Fajr,null,90 min ».
         */
        public String reglagesApi() {
            String icha = minutesIcha > 0 ? minutesIcha + " min" : nombre(angleIcha);
            return nombre(angleFajr) + ",null," + icha;
        }

        /** Minutes ajoutées par l'API à chaque horaire (Imsak, Fajr, Chourouk, Dohr, Asr, Maghrib, Coucher, Icha, Minuit). */
        public String ajustementsApi() {
            return "0,0,0," + precautionDohr + ",0," + precautionMaghrib + ",0,0,0";
        }

        private static String nombre(double v) {
            return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
        }

        public static Methode depuis(String nom) {
            try {
                return valueOf(nom);
            } catch (RuntimeException e) {
                return MAROC;
            }
        }
    }

    private static final double ANGLE_LEVER_COUCHER = 0.833;   // réfraction + rayon du soleil

    private CalculPrieres() {
    }

    /**
     * Calcule les horaires d'une journée.
     *
     * @param asrHanafi true : ombre = 2 fois l'objet (école hanafite) ; false : 1 fois (les autres écoles)
     */
    public static PrayerSchedule calculer(LocalDate date, double latitude, double longitude, ZoneId zone,
                                          Methode methode, boolean asrHanafi) {
        double fuseau = zone.getRules().getOffset(date.atTime(12, 0).atZone(zone).toInstant()).getTotalSeconds() / 3600.0;
        double jour = julien(date) - longitude / (15 * 24.0);

        // Première estimation, puis calcul plus précis à partir de ces heures (comme PrayTimes)
        double[] t = {5, 6, 12, 13, 18, 18, 18};
        for (int passe = 0; passe < 2; passe++) {
            double[] p = new double[t.length];
            for (int i = 0; i < t.length; i++) {
                p[i] = t[i] / 24.0;
            }
            t = new double[] {
                    heureAngle(jour, latitude, methode.angleFajr, p[0], true),
                    heureAngle(jour, latitude, ANGLE_LEVER_COUCHER, p[1], true),
                    midi(jour, p[2]),
                    heureAsr(jour, latitude, asrHanafi ? 2 : 1, p[3]),
                    heureAngle(jour, latitude, ANGLE_LEVER_COUCHER, p[4], false),
                    heureAngle(jour, latitude, ANGLE_LEVER_COUCHER, p[5], false),
                    methode.minutesIcha > 0 ? Double.NaN : heureAngle(jour, latitude, methode.angleIcha, p[6], false)
            };
        }
        // Hautes latitudes : si le soleil ne descend pas assez, on prend une part de la nuit
        double nuit = 24 - (t[4] - t[1]);
        if (Double.isNaN(t[0])) {
            t[0] = t[1] - nuit * methode.angleFajr / 60.0;
        }
        if (methode.minutesIcha > 0) {
            t[6] = t[5] + methode.minutesIcha / 60.0;
        } else if (Double.isNaN(t[6])) {
            t[6] = t[5] + nuit * methode.angleIcha / 60.0;
        }
        double decalage = fuseau - longitude / 15.0;
        LocalTime fajr = heure(t[0] + decalage, 0);
        LocalTime chourouk = heure(t[1] + decalage, 0);
        LocalTime dohr = heure(t[2] + decalage, methode.precautionDohr);
        LocalTime asr = heure(t[3] + decalage, 0);
        LocalTime maghrib = heure(t[5] + decalage, methode.precautionMaghrib);
        LocalTime icha = heure(t[6] + decalage, 0);
        PrayerSchedule s = new PrayerSchedule(date, fajr, dohr, asr, maghrib, icha, PrayerSource.CALCULATED);
        s.setSunrise(chourouk);
        return s;
    }

    // ---------- astronomie ----------

    private static double julien(LocalDate d) {
        int annee = d.getYear();
        int mois = d.getMonthValue();
        if (mois <= 2) {
            annee -= 1;
            mois += 12;
        }
        double a = Math.floor(annee / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (annee + 4716)) + Math.floor(30.6001 * (mois + 1)) + d.getDayOfMonth() + b - 1524.5;
    }

    /** {déclinaison du soleil (degrés), équation du temps (heures)}. */
    private static double[] soleil(double jd) {
        double d = jd - 2451545.0;
        double g = angle(357.529 + 0.98560028 * d);
        double q = angle(280.459 + 0.98564736 * d);
        double l = angle(q + 1.915 * sin(g) + 0.020 * sin(2 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = Math.toDegrees(Math.atan2(cos(e) * sin(l), cos(l))) / 15.0;
        double equation = q / 15.0 - heureModulo(ra);
        double declinaison = Math.toDegrees(Math.asin(sin(e) * sin(l)));
        return new double[] {declinaison, equation};
    }

    private static double midi(double jour, double portion) {
        return heureModulo(12 - soleil(jour + portion)[1]);
    }

    /** Heure où le soleil est à « angle » degrés sous l'horizon, avant (matin) ou après midi. */
    private static double heureAngle(double jour, double latitude, double angleSoleil, double portion, boolean matin) {
        double decl = soleil(jour + portion)[0];
        double cosH = (-sin(angleSoleil) - sin(decl) * sin(latitude)) / (cos(decl) * cos(latitude));
        if (cosH < -1 || cosH > 1) {
            return Double.NaN;
        }
        double t = Math.toDegrees(Math.acos(cosH)) / 15.0;
        double m = midi(jour, portion);
        return m + (matin ? -t : t);
    }

    private static double heureAsr(double jour, double latitude, int facteur, double portion) {
        double decl = soleil(jour + portion)[0];
        double angleSoleil = -Math.toDegrees(Math.atan(1.0 / (facteur + Math.tan(Math.toRadians(Math.abs(latitude - decl))))));
        return heureAngle(jour, latitude, angleSoleil, portion, false);
    }

    /** Heure décimale -> HH:mm, arrondie à la minute, plus une précaution en minutes. */
    private static LocalTime heure(double h, int minutesEnPlus) {
        long minutes = Math.round(heureModulo(h) * 60.0) + minutesEnPlus;
        minutes = ((minutes % 1440) + 1440) % 1440;
        return LocalTime.of((int) (minutes / 60), (int) (minutes % 60));
    }

    private static double sin(double deg) {
        return Math.sin(Math.toRadians(deg));
    }

    private static double cos(double deg) {
        return Math.cos(Math.toRadians(deg));
    }

    private static double angle(double a) {
        return ((a % 360) + 360) % 360;
    }

    private static double heureModulo(double h) {
        return ((h % 24) + 24) % 24;
    }
}
