package com.tawkit.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** Les 5 horaires de prière d'une date. */
public class PrayerSchedule {

    private int id;
    private int mosqueId = 1;      // une seule mosquée dans la version 1.0
    private LocalDate date;
    private LocalTime fajr;
    private LocalTime dohr;
    private LocalTime asr;
    private LocalTime maghrib;
    private LocalTime icha;
    private LocalTime sunrise;     // Chourouk (lever du soleil) : facultatif, ce n'est pas une prière
    private PrayerSource source; 

    public PrayerSchedule() {
        this.source = PrayerSource.MANUAL;
    }

    public PrayerSchedule(LocalDate date, LocalTime fajr, LocalTime dohr, LocalTime asr,
                          LocalTime maghrib, LocalTime icha, PrayerSource source) {
        this.date = date;
        this.fajr = fajr;
        this.dohr = dohr;
        this.asr = asr;
        this.maghrib = maghrib;
        this.icha = icha;
        this.source = source;
    }

    /** Règle RG-02 : Fajr < Dohr < Asr < Maghrib < Icha. */
    public boolean validateTimes() {
        if (date == null || fajr == null || dohr == null || asr == null
                || maghrib == null || icha == null) {
            return false;
        }
        if (sunrise != null && !(fajr.isBefore(sunrise) && sunrise.isBefore(dohr))) {
            return false;   // si le Chourouk est saisi : Fajr < Chourouk < Dohr
        }
        return fajr.isBefore(dohr)
                && dohr.isBefore(asr)
                && asr.isBefore(maghrib)
                && maghrib.isBefore(icha);
    }

    /** Retourne l'horaire d'une prière donnée. */
    public LocalTime getPrayerTime(PrayerType type) {
        switch (type) {
            case FAJR:    return fajr;
            case DOHR:    return dohr;
            case ASR:     return asr;
            case MAGHRIB: return maghrib;
            case ICHA:    return icha;
            default:      return null;
        }
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getMosqueId() { return mosqueId; }
    public void setMosqueId(int mosqueId) { this.mosqueId = mosqueId; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getFajr() { return fajr; }
    public void setFajr(LocalTime fajr) { this.fajr = fajr; }

    public LocalTime getDohr() { return dohr; }
    public void setDohr(LocalTime dohr) { this.dohr = dohr; }

    public LocalTime getAsr() { return asr; }
    public void setAsr(LocalTime asr) { this.asr = asr; }

    public LocalTime getMaghrib() { return maghrib; }
    public void setMaghrib(LocalTime maghrib) { this.maghrib = maghrib; }

    public LocalTime getIcha() { return icha; }
    public void setIcha(LocalTime icha) { this.icha = icha; }

    public LocalTime getSunrise() { return sunrise; }
    public void setSunrise(LocalTime sunrise) { this.sunrise = sunrise; }

    /** Copie indépendante (utilisée pour appliquer les corrections sans toucher à l'original). */
    public PrayerSchedule copie() {
        PrayerSchedule c = new PrayerSchedule(date, fajr, dohr, asr, maghrib, icha, source);
        c.setId(id);
        c.setMosqueId(mosqueId);
        c.setSunrise(sunrise);
        return c;
    }

    public PrayerSource getSource() { return source; }
    public void setSource(PrayerSource source) { this.source = source; }

    @Override
    public String toString() {
        return "PrayerSchedule [id=" + id + ", date=" + date
                + ", fajr=" + fajr + ", dohr=" + dohr + ", asr=" + asr
                + ", maghrib=" + maghrib + ", icha=" + icha
                + ", source=" + source + "]";
    }
}
