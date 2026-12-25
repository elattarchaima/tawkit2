package com.tawkit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import com.tawkit.util.CalculPrieres;
import com.tawkit.util.Json;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Horaires pris sur Internet : lecture de la réponse de l'API, adresse demandée, contrôle de cohérence. */
class HorairesInternetTest {

    /** Réponse de l'API Aladhan (format réel, raccourci à un jour). */
    private static final String REPONSE = """
            {"code":200,"status":"OK","data":[{"timings":{"Fajr":"06:44 (+01)","Sunrise":"08:15 (+01)",
            "Dhuhr":"13:25 (+01)","Asr":"15:55 (+01)","Sunset":"18:20 (+01)","Maghrib":"18:25 (+01)",
            "Isha":"19:45 (+01)","Imsak":"06:34 (+01)","Midnight":"00:22 (+01)"},
            "date":{"readable":"01 Dec 2026","timestamp":"1795996800",
            "gregorian":{"date":"01-12-2026","format":"DD-MM-YYYY","day":"01"},
            "hijri":{"date":"21-06-1448","month":{"ar":"\\u062c\\u0645\\u0627\\u062f\\u0649"}}},
            "meta":{"latitude":34.0209,"method":{"id":99,"name":"Custom","params":{"Fajr":19,"Isha":17}}}}]}
            """;

    @Test
    void lectureDeLaReponseDeLApi() {
        List<PrayerSchedule> jours = HorairesInternet.lireReponse(REPONSE);
        assertEquals(1, jours.size());
        PrayerSchedule s = jours.get(0);
        assertEquals(LocalDate.of(2026, 12, 1), s.getDate());
        assertEquals(LocalTime.of(6, 44), s.getFajr());
        assertEquals(LocalTime.of(8, 15), s.getSunrise());
        assertEquals(LocalTime.of(13, 25), s.getDohr());
        assertEquals(LocalTime.of(19, 45), s.getIcha());
        assertEquals(PrayerSource.INTERNET, s.getSource());
        // Le lecteur JSON décode aussi les caractères \\u (texte arabe)
        Map<String, Object> racine = Json.objet(Json.lire(REPONSE));
        assertTrue(racine.toString().contains("جمادى"));
    }

    @Test
    void adresseAvecLesReglagesDuMaroc() {
        String url = HorairesInternet.adresse(YearMonth.of(2026, 12),
                new HorairesAutomatiques.Lieu("Rabat", 34.0209, -6.8416), CalculPrieres.Methode.MAROC,
                false, ZoneId.of("Africa/Casablanca"));
        assertTrue(url.startsWith("https://api.aladhan.com/v1/calendar/2026/12?"));
        assertTrue(url.contains("latitude=34.0209&longitude=-6.8416"));
        assertTrue(url.contains("method=99&methodSettings=19%2Cnull%2C17"));
        assertTrue(url.contains("tune=0%2C0%2C0%2C5%2C0%2C5%2C0%2C0%2C0"));
        assertTrue(url.contains("school=0"));
        assertTrue(url.contains("timezonestring=Africa%2FCasablanca"));
        assertEquals("18.5,null,90 min", CalculPrieres.Methode.OUMM_AL_QOURA.reglagesApi());
    }

    @Test
    void reponseFausseRefusee() {
        PrayerSchedule calcule = CalculPrieres.calculer(LocalDate.of(2026, 12, 1), 34.0209, -6.8416,
                ZoneId.of("Africa/Casablanca"), CalculPrieres.Methode.MAROC, false);
        PrayerSchedule proche = calcule.copie();
        proche.setFajr(calcule.getFajr().plusMinutes(2));
        assertTrue(HorairesInternet.coherent(proche, calcule));
        PrayerSchedule faux = calcule.copie();
        faux.setFajr(calcule.getFajr().minusMinutes(45));
        assertFalse(HorairesInternet.coherent(faux, calcule));
    }
}
