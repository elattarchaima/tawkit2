package com.tawkit.service;

import static org.junit.jupiter.api.Assertions.*;

import com.tawkit.model.OptionsTawkit;
import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HorairesEffectifsTest {

    private static PrayerSchedule horaires(LocalDate date) {
        PrayerSchedule s = new PrayerSchedule(date, LocalTime.of(6, 30), LocalTime.of(13, 20),
                LocalTime.of(16, 20), LocalTime.of(18, 40), LocalTime.of(20, 0), PrayerSource.MANUAL);
        s.setSunrise(LocalTime.of(7, 55));
        return s;
    }

    @Test
    void sansCorrectionLesHorairesNeChangentPas() {
        PrayerSchedule base = horaires(LocalDate.of(2026, 12, 7));
        PrayerSchedule s = HorairesEffectifs.appliquer(base, new OptionsTawkit(), 0);
        assertEquals(LocalTime.of(13, 20), s.getDohr());
        assertEquals(LocalTime.of(7, 55), s.getSunrise());
    }

    @Test
    void heureEteEtCorrectionsParPriere() {
        OptionsTawkit o = new OptionsTawkit();
        o.setHeureEte(true);
        o.setCorrection(0, 2);    // Fajr +2
        o.setCorrection(3, -3);   // Maghrib -3
        o.setCorrectionChourouk(1);
        PrayerSchedule base = horaires(LocalDate.of(2026, 12, 7));
        PrayerSchedule s = HorairesEffectifs.appliquer(base, o, 0);
        assertEquals(LocalTime.of(7, 32), s.getFajr());
        assertEquals(LocalTime.of(14, 20), s.getDohr());
        assertEquals(LocalTime.of(19, 37), s.getMaghrib());
        assertEquals(LocalTime.of(8, 56), s.getSunrise());
        assertEquals(LocalTime.of(13, 20), base.getDohr(), "les horaires saisis ne sont jamais modifiés");
    }

    @Test
    void joumouaRemplaceLeDohrLeVendredi() {
        OptionsTawkit o = new OptionsTawkit();
        o.setHeureJoumoua(LocalTime.of(13, 0));
        assertEquals(LocalTime.of(13, 0), HorairesEffectifs.appliquer(horaires(LocalDate.of(2026, 12, 11)), o, 0).getDohr());
        assertEquals(LocalTime.of(13, 20), HorairesEffectifs.appliquer(horaires(LocalDate.of(2026, 12, 10)), o, 0).getDohr());
    }

    @Test
    void ichaPlusTrenteMinutesSeulementEnRamadan() {
        OptionsTawkit o = new OptionsTawkit();
        o.setIchaRamadan(true);
        LocalDate ramadan = LocalDate.of(2026, 3, 1);       // Ramadan 1447
        LocalDate horsRamadan = LocalDate.of(2026, 12, 7);
        assertTrue(HorairesEffectifs.estRamadan(ramadan, 0));
        assertFalse(HorairesEffectifs.estRamadan(horsRamadan, 0));
        assertEquals(LocalTime.of(20, 30), HorairesEffectifs.appliquer(horaires(ramadan), o, 0).getIcha());
        assertEquals(LocalTime.of(20, 0), HorairesEffectifs.appliquer(horaires(horsRamadan), o, 0).getIcha());
    }

    @Test
    void correctionQuiCasseLOrdreEstIgnoree() {
        OptionsTawkit o = new OptionsTawkit();
        o.setCorrection(1, 60);   // Dohr 14:20 : toujours valide
        o.setCorrection(2, -60);  // Asr 15:20 < Dohr 14:20 ? non : 15:20 > 14:20, valide
        o.setCorrection(0, 60);   // Fajr 7:30 > Chourouk 7:55 ? non
        o.setCorrectionChourouk(-60); // Chourouk 6:55 < Fajr 7:30 : ordre invalide
        PrayerSchedule base = horaires(LocalDate.of(2026, 12, 7));
        assertSame(base, HorairesEffectifs.appliquer(base, o, 0));
    }

    @Test
    void optionsEnregistreesPuisRelues() {
        OptionsTawkit o = new OptionsTawkit();
        o.setIqama(0, 25);
        o.setModePriere(OptionsTawkit.ModePriere.ECRAN_NOIR);
        o.setHeureJoumoua(LocalTime.of(13, 15));
        o.setBandeauDefilant(true);
        OptionsTawkit r = OptionsTawkit.depuis(o.versMap());
        assertEquals(25, r.getIqama(0));
        assertEquals(OptionsTawkit.ModePriere.ECRAN_NOIR, r.getModePriere());
        assertEquals(LocalTime.of(13, 15), r.getHeureJoumoua());
        assertTrue(r.isBandeauDefilant());
        // Calcul automatique et adhan
        o.setCalculVille("Rabat");
        o.setMethodeCalcul("EGYPTE");
        o.setAsrHanafi(true);
        o.setVolume(35);
        o.setSonPriere(0, false);
        o.setSonPriere(1, true);
        o.setFichierSonFajr("fajr.mp3");
        r = OptionsTawkit.depuis(o.versMap());
        assertEquals("Rabat", r.getCalculVille());
        assertEquals("MAROC", r.getMethodeCalcul());
        assertFalse(r.isAsrHanafi());
        assertEquals(35, r.getVolume());
        assertTrue(!r.isSonPriere(0) && r.isSonPriere(1));
        assertEquals("fajr.mp3", r.getFichierSonFajr());
        assertTrue(new OptionsTawkit().isCalculAuto(), "calcul automatique activé par défaut");
        OptionsTawkit d = OptionsTawkit.depuis(Map.of("iqama.fajr", "abc", "priere.mode", "INCONNU"));
        assertEquals(10, d.getIqama(0), "valeur invalide : valeur par défaut");
        OptionsTawkit anciennes = OptionsTawkit.depuis(Map.of(
                "calcul.methode", "EGYPTE",
                "calcul.asrHanafi", "true"));
        assertEquals("MAROC", anciennes.getMethodeCalcul());
        assertFalse(anciennes.isAsrHanafi());
        assertEquals(OptionsTawkit.ModePriere.INVOCATION, d.getModePriere());
    }
}
