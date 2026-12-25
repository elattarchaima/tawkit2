package com.tawkit.model;

import java.time.Duration;
import java.time.LocalDateTime;

/** Représente la prochaine prière et le temps restant avant celle-ci. */
public class NextPrayer {

    private final String prayerName;
    private final LocalDateTime dateTime;
    private final Duration remainingTime;

    public NextPrayer(String prayerName, LocalDateTime dateTime, Duration remainingTime) {
        this.prayerName = prayerName;
        this.dateTime = dateTime;
        this.remainingTime = remainingTime;
    }

    public String getPrayerName() {
        return prayerName;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public Duration getRemainingTime() {
        return remainingTime;
    }

    @Override
    public String toString() {
        return "NextPrayer [prayerName=" + prayerName
                + ", dateTime=" + dateTime
                + ", remainingTime=" + remainingTime + "]";
    }
}