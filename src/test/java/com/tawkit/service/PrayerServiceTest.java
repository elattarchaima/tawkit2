package com.tawkit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tawkit.dao.PrayerDAO;
import com.tawkit.model.NextPrayer;
import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PrayerServiceTest {

    private static final LocalDate DATE = LocalDate.of(2026, 6, 15);

    // Vérifie que le service choisit Dohr lorsque Fajr est déjà passé.
    @Test
    void determineLaProchainePriere() throws Exception {
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        dao.add(scheduleFor(DATE));
        PrayerService service = new PrayerService(dao, ZoneOffset.UTC);

        NextPrayer result = service.getNextPrayer(Instant.parse("2026-06-15T10:00:00Z"));

        assertEquals("DOHR", result.getPrayerName());
        assertEquals(DATE.atTime(12, 0), result.getDateTime());
    }

    // Vérifie que la durée restante est calculée précisément à partir de l'instant fourni.
    @Test
    void calculeLeTempsRestantAvantLaProchainePriere() throws Exception {
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        dao.add(scheduleFor(DATE));
        PrayerService service = new PrayerService(dao, ZoneOffset.UTC);

        NextPrayer result = service.getNextPrayer(Instant.parse("2026-06-15T11:15:00Z"));

        assertEquals(Duration.ofMinutes(45), result.getRemainingTime());
    }

    // Vérifie qu'après Icha, le prochain horaire est le Fajr du jour suivant.
    @Test
    void passeAuFajrDuLendemainApresIcha() throws Exception {
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        dao.add(scheduleFor(DATE));
        dao.add(scheduleFor(DATE.plusDays(1)));
        PrayerService service = new PrayerService(dao, ZoneOffset.UTC);

        NextPrayer result = service.getNextPrayer(Instant.parse("2026-06-15T20:30:00Z"));

        assertEquals("FAJR", result.getPrayerName());
        assertEquals(DATE.plusDays(1).atTime(5, 0), result.getDateTime());
        assertEquals(Duration.ofHours(8).plusMinutes(30), result.getRemainingTime());
    }

    // Vérifie qu'un horaire incomplet est signalé comme invalide.
    @Test
    void signaleUnHoraireDePriereManquant() {
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        PrayerSchedule schedule = scheduleFor(DATE);
        schedule.setAsr(null);
        dao.add(schedule);
        PrayerService service = new PrayerService(dao, ZoneOffset.UTC);

        PrayerService.PrayerServiceException exception = assertThrows(
                PrayerService.PrayerServiceException.class,
                () -> service.getNextPrayer(Instant.parse("2026-06-15T10:00:00Z")));

        assertEquals("Les horaires enregistrés pour le " + DATE + " sont invalides.",
                exception.getMessage());
    }

    @Test
    void signaleLAbsenceDesHorairesDuJour() {
        PrayerService service = new PrayerService(new InMemoryPrayerDAO(), ZoneOffset.UTC);

        PrayerService.PrayerServiceException exception = assertThrows(
                PrayerService.PrayerServiceException.class,
                () -> service.getNextPrayer(Instant.parse("2026-06-15T10:00:00Z")));

        assertTrue(exception.getMessage().contains(DATE.toString()));
    }

    // Vérifie que l'absence des horaires de demain est signalée après Icha.
    @Test
    void signaleLAbsenceDesHorairesDeDemainApresIcha() {
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        dao.add(scheduleFor(DATE));
        PrayerService service = new PrayerService(dao, ZoneOffset.UTC);

        PrayerService.PrayerServiceException exception = assertThrows(
                PrayerService.PrayerServiceException.class,
                () -> service.getNextPrayer(Instant.parse("2026-06-15T20:30:00Z")));

        assertTrue(exception.getMessage().contains(DATE.plusDays(1).toString()));
    }

    // Vérifie qu'une exception remontée par le DAO est enveloppée par le service.
    @Test
    void enveloppeUneExceptionDuDao() {
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        RuntimeException databaseError = new RuntimeException("Base indisponible");
        dao.setFailure(databaseError);
        PrayerService service = new PrayerService(dao, ZoneOffset.UTC);

        PrayerService.PrayerServiceException exception = assertThrows(
                PrayerService.PrayerServiceException.class,
                () -> service.getNextPrayer(Instant.parse("2026-06-15T10:00:00Z")));

        assertSame(databaseError, exception.getCause());
    }

    // Vérifie la transition marocaine de février 2026, où l'horloge recule d'une heure.
    @Test
    void gereLeReculDeLHeureAuMaroc() throws Exception {
        ZoneId casablanca = ZoneId.of("Africa/Casablanca");
        LocalDate date = LocalDate.of(2026, 2, 15);
        Instant now = Instant.parse("2026-02-15T01:00:00Z");
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        dao.add(scheduleFor(date, LocalTime.of(3, 0)));
        PrayerService service = new PrayerService(dao, casablanca);

        ZonedDateTime avantTransition = Instant.parse("2026-02-15T01:59:00Z").atZone(casablanca);
        ZonedDateTime apresTransition = Instant.parse("2026-02-15T02:00:00Z").atZone(casablanca);
        NextPrayer result = service.getNextPrayer(now);

        assertEquals(ZoneOffset.ofHours(1), avantTransition.getOffset());
        assertEquals(ZoneOffset.UTC, apresTransition.getOffset());
        assertEquals(LocalTime.of(2, 59), avantTransition.toLocalTime());
        assertEquals(LocalTime.of(2, 0), apresTransition.toLocalTime());
        assertEquals("FAJR", result.getPrayerName());
        assertEquals(date.atTime(3, 0), result.getDateTime());
        assertEquals(Duration.ofHours(2), result.getRemainingTime());
        assertEquals(Duration.between(now, result.getDateTime().atZone(casablanca).toInstant()),
                result.getRemainingTime());
    }

    // Vérifie la transition marocaine de mars 2026, où l'horloge avance d'une heure.
    @Test
    void gereLAvanceDeLHeureAuMaroc() throws Exception {
        ZoneId casablanca = ZoneId.of("Africa/Casablanca");
        LocalDate date = LocalDate.of(2026, 3, 22);
        Instant now = Instant.parse("2026-03-22T01:00:00Z");
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        dao.add(scheduleFor(date, LocalTime.of(4, 0)));
        PrayerService service = new PrayerService(dao, casablanca);

        ZonedDateTime avantTransition = Instant.parse("2026-03-22T01:59:00Z").atZone(casablanca);
        ZonedDateTime apresTransition = Instant.parse("2026-03-22T02:00:00Z").atZone(casablanca);
        NextPrayer result = service.getNextPrayer(now);

        assertEquals(ZoneOffset.UTC, avantTransition.getOffset());
        assertEquals(ZoneOffset.ofHours(1), apresTransition.getOffset());
        assertEquals(LocalTime.of(1, 59), avantTransition.toLocalTime());
        assertEquals(LocalTime.of(3, 0), apresTransition.toLocalTime());
        assertEquals("FAJR", result.getPrayerName());
        assertEquals(date.atTime(4, 0), result.getDateTime());
        assertEquals(Duration.ofHours(2), result.getRemainingTime());
        assertEquals(Duration.between(now, result.getDateTime().atZone(casablanca).toInstant()),
                result.getRemainingTime());
    }

    // Vérifie le basculement en mode prière pendant 10 minutes puis le retour à l'affichage normal.
    @Test
    void detecteFenetreDePriereDeDixMinutesPuisRevientAuNormal() {
        InMemoryPrayerDAO dao = new InMemoryPrayerDAO();
        dao.add(scheduleFor(DATE)); // Dohr à 12:00
        PrayerService service = new PrayerService(dao, ZoneOffset.UTC);
        Duration dixMinutes = Duration.ofMinutes(10);

        // Avant 12:00 : affichage normal
        assertTrue(service.getActivePrayer(Instant.parse("2026-06-15T11:59:59Z"), dixMinutes).isEmpty());

        // À 12:00:00 et pendant les 10 minutes : prière DOHR en cours
        PrayerService.ActivePrayer debut = service
                .getActivePrayer(Instant.parse("2026-06-15T12:00:00Z"), dixMinutes)
                .orElseThrow();
        assertEquals(com.tawkit.model.PrayerType.DOHR, debut.type());
        assertEquals(Duration.ofMinutes(10), debut.remainingTime());

        PrayerService.ActivePrayer milieu = service
                .getActivePrayer(Instant.parse("2026-06-15T12:06:30Z"), dixMinutes)
                .orElseThrow();
        assertEquals(com.tawkit.model.PrayerType.DOHR, milieu.type());
        assertEquals(Duration.ofMinutes(3).plusSeconds(30), milieu.remainingTime());

        // À 12:10:00 : les 10 minutes sont terminées -> retour à l'affichage normal
        assertTrue(service.getActivePrayer(Instant.parse("2026-06-15T12:10:00Z"), dixMinutes).isEmpty());
    }

    private static PrayerSchedule scheduleFor(LocalDate date) {
        return new PrayerSchedule(
                date,
                LocalTime.of(5, 0),
                LocalTime.of(12, 0),
                LocalTime.of(15, 0),
                LocalTime.of(18, 0),
                LocalTime.of(20, 0),
                PrayerSource.MANUAL);
    }

    private static PrayerSchedule scheduleFor(LocalDate date, LocalTime fajr) {
        PrayerSchedule schedule = scheduleFor(date);
        schedule.setFajr(fajr);
        return schedule;
    }

    private static final class InMemoryPrayerDAO extends PrayerDAO {
        private final Map<LocalDate, PrayerSchedule> schedules = new HashMap<>();
        private RuntimeException failure;

        private void add(PrayerSchedule schedule) {
            schedules.put(schedule.getDate(), schedule);
        }

        private void setFailure(RuntimeException failure) {
            this.failure = failure;
        }

        @Override
        public PrayerSchedule findByDate(LocalDate date) {
            if (failure != null) {
                throw failure;
            }
            return schedules.get(date);
        }
    }
}
