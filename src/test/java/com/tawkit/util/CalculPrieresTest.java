package com.tawkit.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/**
 * Calcul automatique des horaires. Les valeurs de référence viennent d'une autre bibliothèque
 * d'astronomie (astral, Python) : soleil à 18° / 17° sous l'horizon, lever, midi, Asr, coucher.
 */
class CalculPrieresTest {

    private static final ZoneOffset UTC_PLUS_1 = ZoneOffset.ofHours(1);

    @Test
    void rabatEquinoxeComparéAUneAutreBibliotheque() {
        PrayerSchedule s = CalculPrieres.calculer(LocalDate.of(2026, 3, 20), 34.0209, -6.8416, UTC_PLUS_1,
                CalculPrieres.Methode.LIGUE_MONDIALE, false);
        proche("06:07", s.getFajr());
        proche("07:31", s.getSunrise());
        proche("13:34", s.getDohr());
        proche("17:02", s.getAsr());
        proche("19:38", s.getMaghrib());
        proche("20:57", s.getIcha());
        assertEquals(PrayerSource.CALCULATED, s.getSource());
    }

    @Test
    void alHoceimaEteEtDakhlaHiver() {
        PrayerSchedule ete = CalculPrieres.calculer(LocalDate.of(2026, 6, 21), 35.2517, -3.9372, UTC_PLUS_1,
                CalculPrieres.Methode.LIGUE_MONDIALE, false);
        proche("04:13", ete.getFajr());
        proche("13:17", ete.getDohr());
        proche("22:14", ete.getIcha());
        PrayerSchedule hiver = CalculPrieres.calculer(LocalDate.of(2026, 12, 23), 23.6848, -15.9580, UTC_PLUS_1,
                CalculPrieres.Methode.LIGUE_MONDIALE, false);
        proche("07:21", hiver.getFajr());
        proche("17:03", hiver.getAsr());
        proche("19:23", hiver.getMaghrib());
    }

    @Test
    void methodeMarocEtOrdreDesPrieres() {
        PrayerSchedule ligue = CalculPrieres.calculer(LocalDate.of(2026, 12, 23), 34.0209, -6.8416, UTC_PLUS_1,
                CalculPrieres.Methode.LIGUE_MONDIALE, false);
        PrayerSchedule maroc = CalculPrieres.calculer(LocalDate.of(2026, 12, 23), 34.0209, -6.8416, UTC_PLUS_1,
                CalculPrieres.Methode.MAROC, false);
        assertTrue(maroc.validateTimes(), "Fajr < Chourouk < Dohr < Asr < Maghrib < Icha");
        assertTrue(maroc.getFajr().isBefore(ligue.getFajr()), "Fajr à 19° plus tôt qu'à 18°");
        assertEquals(5, Duration.between(ligue.getDohr(), maroc.getDohr()).toMinutes(), "précaution du Dohr");
    }

    @Test
    void asrHanafiPlusTardEtIchaOummAlQoura() {
        PrayerSchedule standard = CalculPrieres.calculer(LocalDate.of(2026, 3, 20), 34.0209, -6.8416, UTC_PLUS_1,
                CalculPrieres.Methode.OUMM_AL_QOURA, false);
        PrayerSchedule hanafi = CalculPrieres.calculer(LocalDate.of(2026, 3, 20), 34.0209, -6.8416, UTC_PLUS_1,
                CalculPrieres.Methode.OUMM_AL_QOURA, true);
        assertTrue(hanafi.getAsr().isAfter(standard.getAsr()));
        assertEquals(90, Duration.between(standard.getMaghrib(), standard.getIcha()).toMinutes());
    }

    @Test
    void villesDuMaroc() {
        assertNotNull(Villes.chercher("rabat"));
        assertEquals("Al Hoceima", Villes.chercher("al-hoceima").nom());
        assertEquals("Fes", Villes.chercher("Fès").nom());
        assertEquals("Tanger", Villes.chercher("Tangier").nom());
        assertEquals("Rabat", Villes.chercher("الرباط").nom());
        assertNull(Villes.chercher("Ville inconnue"));
    }

    private static void proche(String attendu, LocalTime calcule) {
        long ecart = Math.abs(Duration.between(LocalTime.parse(attendu), calcule).toMinutes());
        assertTrue(ecart <= 2, "attendu " + attendu + " ±2 min, calculé " + calcule);
    }
}
