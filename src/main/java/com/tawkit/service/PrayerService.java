package com.tawkit.service;

import com.tawkit.dao.PrayerDAO;
import com.tawkit.model.NextPrayer;
import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerType;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.Optional;

/** Fournit la prochaine prière à partir des horaires enregistrés. */
public class PrayerService {

    private final PrayerDAO prayerDAO;
    private final ZoneId zoneId;

    public PrayerService(PrayerDAO prayerDAO) {
        this(prayerDAO, ZoneId.systemDefault());
    }

    public PrayerService(PrayerDAO prayerDAO, ZoneId zoneId) {
        this.prayerDAO = Objects.requireNonNull(prayerDAO, "Le DAO ne peut pas être nul.");
        this.zoneId = Objects.requireNonNull(zoneId, "Le fuseau horaire ne peut pas être nul.");
    }

    /** Calcule la prochaine prière à l'instant présent. */
    public NextPrayer getNextPrayer() throws PrayerServiceException {
        return getNextPrayer(Instant.now());
    }

    /** Variante avec un instant fourni, utile pour les tests et les appels déterministes. */
    public NextPrayer getNextPrayer(Instant now) throws PrayerServiceException {
        Objects.requireNonNull(now, "L'instant de référence ne peut pas être nul.");

        LocalDate dateToday = now.atZone(zoneId).toLocalDate();
        PrayerSchedule today = loadSchedule(dateToday);

        for (PrayerType type : PrayerType.values()) {
            LocalTime prayerTime = today.getPrayerTime(type);
            ZonedDateTime prayerDateTime = atPrayerTime(today.getDate(), prayerTime);
            if (prayerDateTime.toInstant().isAfter(now)) {
                return createNextPrayer(type, prayerDateTime, now);
            }
        }

        LocalDate tomorrowDate = dateToday.plusDays(1);
        PrayerSchedule tomorrow = loadSchedule(tomorrowDate);
        ZonedDateTime fajrDateTime = atPrayerTime(
                tomorrow.getDate(), tomorrow.getPrayerTime(PrayerType.FAJR));
        if (!fajrDateTime.toInstant().isAfter(now)) {
            throw new PrayerServiceException("L'horaire de Fajr du lendemain n'est pas dans le futur.");
        }
        return createNextPrayer(PrayerType.FAJR, fajrDateTime, now);
    }

    /**
     * Indique si l'instant donné se trouve dans la fenêtre d'une prière en cours
     * (entre l'heure de la prière et heure + {@code prayerWindow}, par ex. 10 minutes).
     */
    public Optional<ActivePrayer> getActivePrayer(Instant now, Duration prayerWindow) {
        Objects.requireNonNull(now, "L'instant de référence ne peut pas être nul.");
        Objects.requireNonNull(prayerWindow, "La durée de prière ne peut pas être nulle.");
        if (prayerWindow.isZero() || prayerWindow.isNegative()) {
            return Optional.empty();
        }

        LocalDate today = now.atZone(zoneId).toLocalDate();
        PrayerSchedule schedule = prayerDAO.findByDate(today);
        if (schedule == null || !today.equals(schedule.getDate()) || !schedule.validateTimes()) {
            return Optional.empty();
        }

        PrayerType[] types = PrayerType.values();
        for (int i = types.length - 1; i >= 0; i--) {
            PrayerType type = types[i];
            LocalTime prayerTime = schedule.getPrayerTime(type);
            if (prayerTime == null) {
                continue;
            }
            Instant start = LocalDateTime.of(today, prayerTime).atZone(zoneId).toInstant();
            Instant end = start.plus(prayerWindow);
            if (!now.isBefore(start) && now.isBefore(end)) {
                return Optional.of(new ActivePrayer(type, prayerTime, Duration.between(now, end)));
            }
        }
        return Optional.empty();
    }

    /** Prière en cours et temps restant avant le retour à l'affichage normal. */
    public record ActivePrayer(PrayerType type, LocalTime prayerTime, Duration remainingTime) {
    }

    private PrayerSchedule loadSchedule(LocalDate date) throws PrayerServiceException {
        final PrayerSchedule schedule;
        try {
            schedule = prayerDAO.findByDate(date);
        } catch (RuntimeException exception) {
            throw new PrayerServiceException(
                    "Erreur lors de l'accès aux horaires de prière du " + date + ".", exception);
        }

        if (schedule == null) {
            throw new PrayerServiceException(
                    "Aucun horaire disponible pour le " + date
                            + " (le DAO ne distingue pas une absence d'horaire d'une erreur SQL).");
        }
        if (!date.equals(schedule.getDate()) || !schedule.validateTimes()) {
            throw new PrayerServiceException("Les horaires enregistrés pour le " + date + " sont invalides.");
        }
        return schedule;
    }

    private ZonedDateTime atPrayerTime(LocalDate date, LocalTime time) throws PrayerServiceException {
        if (time == null) {
            throw new PrayerServiceException("Un horaire de prière est manquant pour le " + date + ".");
        }
        return LocalDateTime.of(date, time).atZone(zoneId);
    }

    private NextPrayer createNextPrayer(PrayerType type, ZonedDateTime prayerDateTime, Instant now) {
        Duration remainingTime = Duration.between(now, prayerDateTime.toInstant());
        return new NextPrayer(type.name(), prayerDateTime.toLocalDateTime(), remainingTime);
    }

    /** Signale l'absence d'horaires ou une erreur pendant la recherche de la prochaine prière. */
    public static class PrayerServiceException extends Exception {
        public PrayerServiceException(String message) {
            super(message);
        }

        public PrayerServiceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
