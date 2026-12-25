package com.tawkit.service;

import com.tawkit.model.OptionsTawkit;
import com.tawkit.model.PrayerSchedule;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

/**
 * Calcule les horaires réellement affichés à partir des horaires saisis :
 * heure d'été (+1 h), corrections par prière, Icha +30 min pendant le Ramadan,
 * et heure de la Joumou'a le vendredi. Les horaires enregistrés ne sont jamais modifiés.
 */
public final class HorairesEffectifs {

    private HorairesEffectifs() {
    }

    /**
     * @param base           horaires saisis pour la date (peut être null)
     * @param options        réglages de correction
     * @param decalageHijri  décalage de la date hégirienne (pour savoir si c'est le Ramadan)
     * @return les horaires corrigés, ou les horaires saisis si les corrections rendent l'ordre invalide
     */
    public static PrayerSchedule appliquer(PrayerSchedule base, OptionsTawkit options, int decalageHijri) {
        if (base == null || options == null || base.getDate() == null) {
            return base;
        }
        PrayerSchedule s = base.copie();
        int ete = options.isHeureEte() ? 60 : 0;

        s.setFajr(decaler(base.getFajr(), ete + options.getCorrection(0)));
        s.setDohr(decaler(base.getDohr(), ete + options.getCorrection(1)));
        s.setAsr(decaler(base.getAsr(), ete + options.getCorrection(2)));
        s.setMaghrib(decaler(base.getMaghrib(), ete + options.getCorrection(3)));
        int ramadan = options.isIchaRamadan() && estRamadan(base.getDate(), decalageHijri) ? 30 : 0;
        s.setIcha(decaler(base.getIcha(), ete + options.getCorrection(4) + ramadan));
        if (base.getSunrise() != null) {
            s.setSunrise(decaler(base.getSunrise(), ete + options.getCorrectionChourouk()));
        }

        // Vendredi : l'heure de la Joumou'a remplace le Dohr si elle est renseignée
        if (options.getHeureJoumoua() != null && base.getDate().getDayOfWeek() == DayOfWeek.FRIDAY) {
            s.setDohr(options.getHeureJoumoua());
        }

        return s.validateTimes() ? s : base;
    }

    /** Vrai si la date (avec le décalage hégirien réglé) tombe pendant le mois de Ramadan. */
    public static boolean estRamadan(LocalDate date, int decalageHijri) {
        try {
            return HijrahDate.from(date.plusDays(decalageHijri)).get(ChronoField.MONTH_OF_YEAR) == 9;
        } catch (DateTimeException e) {
            return false;
        }
    }

    private static LocalTime decaler(LocalTime t, int minutes) {
        return t == null ? null : t.plusMinutes(minutes);
    }
}
