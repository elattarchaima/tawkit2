package com.tawkit.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class PrayerScheduleAndSettingsTest {

    @Test
    void valideOrdreCroissantDesHoraires() {
        PrayerSchedule valide = new PrayerSchedule(
                LocalDate.of(2026, 6, 15),
                LocalTime.of(4, 30),
                LocalTime.of(13, 30),
                LocalTime.of(17, 15),
                LocalTime.of(20, 40),
                LocalTime.of(22, 10),
                PrayerSource.MANUAL);
        assertTrue(valide.validateTimes());
        assertEquals(LocalTime.of(17, 15), valide.getPrayerTime(PrayerType.ASR));
    }

    @Test
    void refuseHorairesDesordonnesOuManquants() {
        PrayerSchedule desordre = new PrayerSchedule(
                LocalDate.of(2026, 6, 15),
                LocalTime.of(14, 0),
                LocalTime.of(13, 30),
                LocalTime.of(17, 15),
                LocalTime.of(20, 40),
                LocalTime.of(22, 10),
                PrayerSource.MANUAL);
        assertFalse(desordre.validateTimes());

        desordre.setFajr(null);
        assertFalse(desordre.validateTimes());
    }

    @Test
    void reglageAffichageParDefautConforme() {
        DisplaySettings settings = new DisplaySettings();
        assertEquals("SOMBRE", settings.getTheme());
        assertEquals("#0B3D2E", settings.getBackgroundColor());
        assertEquals("#FFFFFF", settings.getTextColor());
        assertEquals("#F5C542", settings.getHighlightColor());
        assertEquals("MOYEN", settings.getFontSize());
        assertTrue(settings.isShowHijriDate());
        assertTrue(settings.isShowMessages());
        assertTrue(settings.isShowMosqueName());
        assertTrue(settings.isShowGregorianDate());
        assertTrue(settings.isShowWeekday());
        assertTrue(settings.isShowCountdown());
        assertEquals(15, settings.getMessageDuration());
    }
}
