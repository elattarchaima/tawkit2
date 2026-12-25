package com.tawkit.model;

import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Réglages avancés de l'écran (inspirés de Tawkit) : iqama, corrections des horaires,
 * Joumou'a, écran pendant la prière, adhkar, alerte sonore, bandeau défilant, Chourouk.
 * Ils sont rangés dans la table app_option (clé / valeur) par OptionsDAO.
 */
public class OptionsTawkit {

    /** Les 5 prières, dans l'ordre (indices utilisés dans les tableaux ci-dessous). */
    public static final String[] CLES_PRIERES = {"fajr", "dohr", "asr", "maghrib", "icha"};
    public static final String METHODE_MAROC = "MAROC";
    public static final boolean ASR_STANDARD = false;

    /** Ce que l'écran affiche pendant la prière. */
    public enum ModePriere {
        INVOCATION,   // cadre « Prière en cours » avec une invocation
        ECRAN_NOIR,   // écran noir avec seulement l'heure (évite de distraire les fidèles)
        AUCUN         // l'écran ne change pas
    }

    // ----- Iqama (minutes après l'adhan) -----
    private boolean afficherIqama = true;
    private int[] iqama = {10, 10, 10, 10, 10};

    // ----- Corrections des horaires (sans ressaisir les horaires) -----
    private boolean heureEte = false;          // +1 h sur tous les horaires
    private boolean ichaRamadan = false;       // +30 min sur Icha pendant le mois de Ramadan
    private int[] corrections = {0, 0, 0, 0, 0};
    private int correctionChourouk = 0;

    // ----- Joumou'a -----
    private LocalTime heureJoumoua = null;     // si renseignée, remplace le Dohr le vendredi

    // ----- Chourouk -----
    private boolean afficherChourouk = true;

    // ----- Écran pendant la prière -----
    private ModePriere modePriere = ModePriere.INVOCATION;
    private int[] dureePriere = {10, 10, 10, 10, 10};   // minutes, à partir de l'iqama
    private boolean horlogeEcranNoir = true;

    // ----- Adhkar après la prière -----
    private boolean adhkarActifs = true;
    private int dureeAdhkar = 5;               // minutes

    // ----- Alerte sonore à l'heure de l'adhan -----
    private boolean sonActif = true;
    private String fichierSon = "";
    private String fichierSonFajr = "";        // adhan du Fajr (facultatif)
    private int volume = 80;                   // 0 à 100 %
    private boolean[] sonPrieres = {true, true, true, true, true};
    // ----- Calcul automatique des horaires -----
    private boolean calculAuto = true;
    /** Horaires pris sur Internet (API Aladhan) quand la connexion marche, sinon calculés. */
    private boolean horairesInternet = true;
    /** Position de l'ordinateur détectée automatiquement (par Internet) au démarrage et chaque jour. */
    private boolean localisationAuto = true;
    private String calculVille = "";           // vide : la ville de la mosquée
    private String latitude = "";              // vide : coordonnées de la ville
    private String longitude = "";

    // ----- Bandeau des messages -----
    private boolean bandeauDefilant = false;

    /** Lit les options enregistrées ; une valeur absente ou invalide garde sa valeur par défaut. */
    public static OptionsTawkit depuis(Map<String, String> m) {
        OptionsTawkit o = new OptionsTawkit();
        o.afficherIqama = bool(m, "iqama.afficher", o.afficherIqama);
        o.heureEte = bool(m, "correction.heureEte", o.heureEte);
        o.ichaRamadan = bool(m, "correction.ichaRamadan", o.ichaRamadan);
        o.correctionChourouk = entier(m, "correction.chourouk", o.correctionChourouk, -60, 60);
        for (int i = 0; i < 5; i++) {
            String p = CLES_PRIERES[i];
            o.iqama[i] = entier(m, "iqama." + p, o.iqama[i], 0, 60);
            o.corrections[i] = entier(m, "correction." + p, o.corrections[i], -60, 60);
            o.dureePriere[i] = entier(m, "priere.duree." + p, o.dureePriere[i], 1, 60);
        }
        o.heureJoumoua = heure(m.get("joumoua.heure"));
        o.afficherChourouk = bool(m, "chourouk.afficher", o.afficherChourouk);
        try {
            o.modePriere = ModePriere.valueOf(m.getOrDefault("priere.mode", o.modePriere.name()));
        } catch (IllegalArgumentException ignored) {
            // valeur inconnue : on garde le mode par défaut
        }
        o.horlogeEcranNoir = bool(m, "priere.horlogeEcranNoir", o.horlogeEcranNoir);
        o.adhkarActifs = bool(m, "adhkar.actifs", o.adhkarActifs);
        o.dureeAdhkar = entier(m, "adhkar.duree", o.dureeAdhkar, 1, 30);
        o.sonActif = bool(m, "son.actif", o.sonActif);
        o.fichierSon = m.getOrDefault("son.fichier", "");
        o.fichierSonFajr = m.getOrDefault("son.fichierFajr", "");
        o.volume = entier(m, "son.volume", o.volume, 0, 100);
        for (int i = 0; i < 5; i++) {
            o.sonPrieres[i] = bool(m, "son." + CLES_PRIERES[i], true);
        }
        o.calculAuto = bool(m, "calcul.auto", o.calculAuto);
        o.horairesInternet = bool(m, "calcul.internet", o.horairesInternet);
        o.localisationAuto = bool(m, "localisation.auto", o.localisationAuto);
        o.calculVille = m.getOrDefault("calcul.ville", "");
        o.latitude = m.getOrDefault("calcul.latitude", "");
        o.longitude = m.getOrDefault("calcul.longitude", "");
        // Le contexte marocain impose toujours la méthode des Habous et le calcul Asr Standard.
        // Les anciennes valeurs SQLite sont volontairement ignorées.
        // Réglages imposés pour tous les utilisateurs du Maroc.
        o.bandeauDefilant = bool(m, "bandeau.defilant", o.bandeauDefilant);
        return o;
    }

    /** Toutes les options, prêtes à être enregistrées. */
    public Map<String, String> versMap() {
        Map<String, String> m = new HashMap<>();
        m.put("iqama.afficher", String.valueOf(afficherIqama));
        m.put("correction.heureEte", String.valueOf(heureEte));
        m.put("correction.ichaRamadan", String.valueOf(ichaRamadan));
        m.put("correction.chourouk", String.valueOf(correctionChourouk));
        for (int i = 0; i < 5; i++) {
            String p = CLES_PRIERES[i];
            m.put("iqama." + p, String.valueOf(iqama[i]));
            m.put("correction." + p, String.valueOf(corrections[i]));
            m.put("priere.duree." + p, String.valueOf(dureePriere[i]));
        }
        m.put("joumoua.heure", heureJoumoua == null ? "" : heureJoumoua.toString());
        m.put("chourouk.afficher", String.valueOf(afficherChourouk));
        m.put("priere.mode", modePriere.name());
        m.put("priere.horlogeEcranNoir", String.valueOf(horlogeEcranNoir));
        m.put("adhkar.actifs", String.valueOf(adhkarActifs));
        m.put("adhkar.duree", String.valueOf(dureeAdhkar));
        m.put("son.actif", String.valueOf(sonActif));
        m.put("son.fichier", fichierSon == null ? "" : fichierSon);
        m.put("son.fichierFajr", fichierSonFajr == null ? "" : fichierSonFajr);
        m.put("son.volume", String.valueOf(volume));
        for (int i = 0; i < 5; i++) {
            m.put("son." + CLES_PRIERES[i], String.valueOf(sonPrieres[i]));
        }
        m.put("calcul.auto", String.valueOf(calculAuto));
        m.put("calcul.internet", String.valueOf(horairesInternet));
        m.put("localisation.auto", String.valueOf(localisationAuto));
        m.put("calcul.ville", calculVille == null ? "" : calculVille);
        m.put("calcul.latitude", latitude == null ? "" : latitude);
        m.put("calcul.longitude", longitude == null ? "" : longitude);
        m.put("calcul.methode", METHODE_MAROC);
        m.put("calcul.asrHanafi", String.valueOf(ASR_STANDARD));
        m.put("bandeau.defilant", String.valueOf(bandeauDefilant));
        return m;
    }

    // ---------- conversions sûres ----------

    private static boolean bool(Map<String, String> m, String cle, boolean defaut) {
        String v = m.get(cle);
        return v == null ? defaut : Boolean.parseBoolean(v.trim());
    }

    private static int entier(Map<String, String> m, String cle, int defaut, int min, int max) {
        try {
            int v = Integer.parseInt(m.getOrDefault(cle, String.valueOf(defaut)).trim());
            return Math.max(min, Math.min(max, v));
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    private static LocalTime heure(String v) {
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(v.trim());
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    // ---------- accesseurs ----------

    public boolean isAfficherIqama() { return afficherIqama; }
    public void setAfficherIqama(boolean v) { afficherIqama = v; }

    /** Minutes d'iqama de la prière i (0 = Fajr … 4 = Icha). */
    public int getIqama(int i) { return iqama[i]; }
    public void setIqama(int i, int minutes) { iqama[i] = Math.max(0, Math.min(60, minutes)); }

    public boolean isHeureEte() { return heureEte; }
    public void setHeureEte(boolean v) { heureEte = v; }

    public boolean isIchaRamadan() { return ichaRamadan; }
    public void setIchaRamadan(boolean v) { ichaRamadan = v; }

    /** Correction en minutes de la prière i (0 = Fajr … 4 = Icha). */
    public int getCorrection(int i) { return corrections[i]; }
    public void setCorrection(int i, int minutes) { corrections[i] = Math.max(-60, Math.min(60, minutes)); }

    public int getCorrectionChourouk() { return correctionChourouk; }
    public void setCorrectionChourouk(int v) { correctionChourouk = Math.max(-60, Math.min(60, v)); }

    public LocalTime getHeureJoumoua() { return heureJoumoua; }
    public void setHeureJoumoua(LocalTime v) { heureJoumoua = v; }

    public boolean isAfficherChourouk() { return afficherChourouk; }
    public void setAfficherChourouk(boolean v) { afficherChourouk = v; }

    public ModePriere getModePriere() { return modePriere; }
    public void setModePriere(ModePriere v) { modePriere = v == null ? ModePriere.INVOCATION : v; }

    /** Durée en minutes de l'écran « prière » pour la prière i, comptée à partir de l'iqama. */
    public int getDureePriere(int i) { return dureePriere[i]; }
    public void setDureePriere(int i, int minutes) { dureePriere[i] = Math.max(1, Math.min(60, minutes)); }

    public boolean isHorlogeEcranNoir() { return horlogeEcranNoir; }
    public void setHorlogeEcranNoir(boolean v) { horlogeEcranNoir = v; }

    public boolean isAdhkarActifs() { return adhkarActifs; }
    public void setAdhkarActifs(boolean v) { adhkarActifs = v; }

    public int getDureeAdhkar() { return dureeAdhkar; }
    public void setDureeAdhkar(int v) { dureeAdhkar = Math.max(1, Math.min(30, v)); }

    public boolean isSonActif() { return sonActif; }
    public void setSonActif(boolean v) { sonActif = v; }

    public String getFichierSon() { return fichierSon; }
    public void setFichierSon(String v) { fichierSon = v == null ? "" : v; }

    public String getFichierSonFajr() { return fichierSonFajr; }
    public void setFichierSonFajr(String v) { fichierSonFajr = v == null ? "" : v; }
    public int getVolume() { return volume; }
    public void setVolume(int v) { volume = Math.max(0, Math.min(100, v)); }
    public boolean isSonPriere(int i) { return sonPrieres[i]; }
    public void setSonPriere(int i, boolean v) { sonPrieres[i] = v; }
    public boolean isCalculAuto() { return calculAuto; }
    public void setCalculAuto(boolean v) { calculAuto = v; }
    public boolean isHorairesInternet() { return horairesInternet; }
    public void setHorairesInternet(boolean v) { horairesInternet = v; }
    public boolean isLocalisationAuto() { return localisationAuto; }
    public void setLocalisationAuto(boolean v) { localisationAuto = v; }
    public String getCalculVille() { return calculVille; }
    public void setCalculVille(String v) { calculVille = v == null ? "" : v.trim(); }
    public String getLatitude() { return latitude; }
    public void setLatitude(String v) { latitude = v == null ? "" : v.trim(); }
    public String getLongitude() { return longitude; }
    public void setLongitude(String v) { longitude = v == null ? "" : v.trim(); }
    public String getMethodeCalcul() { return METHODE_MAROC; }
    public void setMethodeCalcul(String v) { /* Conservé pour compatibilité SQLite : valeur imposée. */ }
    public boolean isAsrHanafi() { return ASR_STANDARD; }
    public void setAsrHanafi(boolean v) { /* Conservé pour compatibilité SQLite : valeur imposée. */ }
    public boolean isBandeauDefilant() { return bandeauDefilant; }
    public void setBandeauDefilant(boolean v) { bandeauDefilant = v; }
}
