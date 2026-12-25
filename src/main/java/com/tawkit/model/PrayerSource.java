package com.tawkit.model;

/** Origine d'un horaire de prière. */
public enum PrayerSource {
    MANUAL,      // saisi par l'administrateur
    CALCULATED,  // calculé par l'application
    CORRECTED,   // calculé puis corrigé à la main
    IMPORTED,    // importé depuis un fichier CSV
    INTERNET     // pris sur Internet (API Aladhan), remplacé par le calcul si besoin
}
