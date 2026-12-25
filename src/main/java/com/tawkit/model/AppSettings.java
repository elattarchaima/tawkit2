package com.tawkit.model;

/** Paramètres généraux de l'application. */
public class AppSettings {

    private int id = 1;             // une seule ligne de paramètres
    private String timeFormat;      // "24h" ou "12h"
    private String language;        // "fr" par défaut
    private int hijriOffset;        // décalage de la date hégirienne (-2 à +2)

    public AppSettings() {
        this.timeFormat = "24h";
        this.language = "fr";
        this.hijriOffset = 0;
    }

    public AppSettings(String timeFormat, String language, int hijriOffset) {
        this.timeFormat = timeFormat;
        this.language = language;
        this.hijriOffset = hijriOffset;
    }

    public void updateSettings(String timeFormat, String language, int hijriOffset) {
        this.timeFormat = timeFormat;
        this.language = language;
        this.hijriOffset = hijriOffset;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTimeFormat() { return timeFormat; }
    public void setTimeFormat(String timeFormat) { this.timeFormat = timeFormat; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public int getHijriOffset() { return hijriOffset; }
    public void setHijriOffset(int hijriOffset) { this.hijriOffset = hijriOffset; }

    @Override
    public String toString() {
        return "AppSettings [timeFormat=" + timeFormat + ", language=" + language
                + ", hijriOffset=" + hijriOffset + "]";
    }
}
