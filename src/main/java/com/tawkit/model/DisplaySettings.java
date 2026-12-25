package com.tawkit.model;

/** Réglages d'apparence de l'écran Display. */
public class DisplaySettings {

    private int id = 1;                 // une seule ligne de réglages
    private String theme;               // "SOMBRE" ou "CLAIR"
    private String backgroundColor;     // ex : "#0B3D2E"
    private String textColor;
    private String highlightColor;
    private String backgroundImage;     // chemin du fichier, "" si aucune
    private String fontSize;            // "PETIT", "MOYEN" ou "GRAND"
    private boolean showHijriDate;
    private boolean showMessages;
    private boolean showMosqueName;
    private boolean showGregorianDate;
    private boolean showWeekday;
    private boolean showCountdown;
    private int messageDuration;        // durée d'affichage d'un message (secondes)

    public DisplaySettings() {
        resetDefaults();
    }

    public void updateSettings(String theme, String backgroundColor, String textColor,
                               String highlightColor, String backgroundImage, String fontSize,
                               boolean showHijriDate, boolean showMessages,
                               boolean showMosqueName, int messageDuration) {
        updateSettings(theme, backgroundColor, textColor, highlightColor, backgroundImage, fontSize,
                showHijriDate, showMessages, showMosqueName, true, true, true, messageDuration);
    }

    public void updateSettings(String theme, String backgroundColor, String textColor,
                               String highlightColor, String backgroundImage, String fontSize,
                               boolean showHijriDate, boolean showMessages,
                               boolean showMosqueName, boolean showGregorianDate,
                               boolean showWeekday, boolean showCountdown, int messageDuration) {
        this.theme = theme;
        this.backgroundColor = backgroundColor;
        this.textColor = textColor;
        this.highlightColor = highlightColor;
        this.backgroundImage = backgroundImage;
        this.fontSize = fontSize;
        this.showHijriDate = showHijriDate;
        this.showMessages = showMessages;
        this.showMosqueName = showMosqueName;
        this.showGregorianDate = showGregorianDate;
        this.showWeekday = showWeekday;
        this.showCountdown = showCountdown;
        this.messageDuration = messageDuration;
    }

    /** Remet les valeurs par défaut (EF-A26). */
    public void resetDefaults() {
        this.theme = "SOMBRE";
        this.backgroundColor = "#0B3D2E";
        this.textColor = "#FFFFFF";
        this.highlightColor = "#F5C542";
        this.backgroundImage = "";
        this.fontSize = "MOYEN";
        this.showHijriDate = true;
        this.showMessages = true;
        this.showMosqueName = true;
        this.showGregorianDate = true;
        this.showWeekday = true;
        this.showCountdown = true;
        this.messageDuration = 15;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public String getBackgroundColor() { return backgroundColor; }
    public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }

    public String getTextColor() { return textColor; }
    public void setTextColor(String textColor) { this.textColor = textColor; }

    public String getHighlightColor() { return highlightColor; }
    public void setHighlightColor(String highlightColor) { this.highlightColor = highlightColor; }

    public String getBackgroundImage() { return backgroundImage; }
    public void setBackgroundImage(String backgroundImage) { this.backgroundImage = backgroundImage; }

    public String getFontSize() { return fontSize; }
    public void setFontSize(String fontSize) { this.fontSize = fontSize; }

    public boolean isShowHijriDate() { return showHijriDate; }
    public void setShowHijriDate(boolean showHijriDate) { this.showHijriDate = showHijriDate; }

    public boolean isShowMessages() { return showMessages; }
    public void setShowMessages(boolean showMessages) { this.showMessages = showMessages; }

    public boolean isShowMosqueName() { return showMosqueName; }
    public void setShowMosqueName(boolean showMosqueName) { this.showMosqueName = showMosqueName; }

    public boolean isShowGregorianDate() { return showGregorianDate; }
    public void setShowGregorianDate(boolean showGregorianDate) { this.showGregorianDate = showGregorianDate; }

    public boolean isShowWeekday() { return showWeekday; }
    public void setShowWeekday(boolean showWeekday) { this.showWeekday = showWeekday; }

    public boolean isShowCountdown() { return showCountdown; }
    public void setShowCountdown(boolean showCountdown) { this.showCountdown = showCountdown; }

    public int getMessageDuration() { return messageDuration; }
    public void setMessageDuration(int messageDuration) { this.messageDuration = messageDuration; }

    @Override
    public String toString() {
        return "DisplaySettings [theme=" + theme + ", bg=" + backgroundColor
                + ", text=" + textColor + ", highlight=" + highlightColor
                + ", image=" + backgroundImage + ", fontSize=" + fontSize
                + ", hijri=" + showHijriDate + ", messages=" + showMessages
                + ", mosqueName=" + showMosqueName + ", gregorian=" + showGregorianDate
                + ", weekday=" + showWeekday + ", countdown=" + showCountdown
                + ", duration=" + messageDuration + "s]";
    }
}
