package com.tawkit.service;

import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.OptionsDAO;
import com.tawkit.dao.PrayerDAO;
import com.tawkit.model.Mosque;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import com.tawkit.util.CalculPrieres;
import com.tawkit.util.Villes;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Remplit automatiquement les horaires des jours à venir, calculés pour la ville de la mosquée.
 * Les horaires saisis ou corrigés à la main ne sont jamais remplacés.
 */
public final class HorairesAutomatiques {

    /** Lieu utilisé pour le calcul (null si la ville est inconnue et sans coordonnées). */
    public record Lieu(String nom, double latitude, double longitude) {
    }

    private HorairesAutomatiques() {
    }

    /** Lieu du calcul : coordonnées saisies, sinon la ville choisie, sinon la ville de la mosquée. */
    public static Lieu lieu(OptionsTawkit o, Mosque mosque) {
        String nom = !o.getCalculVille().isBlank() ? o.getCalculVille() : mosque == null ? "" : mosque.getCity();
        try {
            if (!o.getLatitude().isBlank() && !o.getLongitude().isBlank()) {
                double lat = Double.parseDouble(o.getLatitude().replace(',', '.'));
                double lon = Double.parseDouble(o.getLongitude().replace(',', '.'));
                if (Math.abs(lat) <= 66 && Math.abs(lon) <= 180) {
                    return new Lieu(nom == null ? "" : nom, lat, lon);
                }
            }
        } catch (NumberFormatException ignored) {
            // coordonnées invalides : on essaie avec le nom de la ville
        }
        Villes.Ville v = Villes.chercher(nom);
        return v == null ? null : new Lieu(v.nom(), v.latitude(), v.longitude());
    }

    /** Ajoute les horaires calculés des jours qui n'en ont pas encore. Retourne le nombre de jours ajoutés. */
    public static int garantir(int jours) {
        return remplir(jours, false);
    }

    /**
     * Recalcule (ville ou méthode changée) : les jours calculés à partir d'aujourd'hui sont
     * remplacés ; les jours saisis ou corrigés à la main sont gardés.
     */
    public static int recalculer(int jours) {
        return remplir(jours, true);
    }

    private static int remplir(int jours, boolean remplacer) {
        try {
            OptionsTawkit o = OptionsTawkit.depuis(new OptionsDAO().lireTout());
            if (!o.isCalculAuto()) {
                System.err.println("Horaires automatiques désactivés (case « Calcul automatique » décochée).");
                return 0;
            }
            Mosque mosque = new MosqueDAO().find();
            Lieu lieu = lieu(o, mosque);
            if (lieu == null) {
                System.err.println("Horaires non calculés : ville inconnue (« "
                        + (!o.getCalculVille().isBlank() ? o.getCalculVille() : mosque == null ? "" : mosque.getCity())
                        + " ») et pas de coordonnées.");
                return 0;
            }
            PrayerDAO dao = new PrayerDAO();
            CalculPrieres.Methode methode = CalculPrieres.Methode.depuis(o.getMethodeCalcul());
            ZoneId zone = ZoneId.systemDefault();
            LocalDate jour = LocalDate.now(zone);
            int ajoutes = 0;
            for (int i = 0; i < jours; i++, jour = jour.plusDays(1)) {
                PrayerSchedule existant = dao.findByDate(jour);
                if (existant != null) {
                    // Seuls les jours calculés ou pris sur Internet sont refaits ; jamais ceux saisis à la main
                    boolean automatique = existant.getSource() == PrayerSource.CALCULATED
                            || existant.getSource() == PrayerSource.INTERNET;
                    if (!remplacer || !automatique) {
                        continue;
                    }
                }
                PrayerSchedule calcule = CalculPrieres.calculer(jour, lieu.latitude(), lieu.longitude(), zone,
                        methode, o.isAsrHanafi());
                if (existant != null) {
                    // Mise à jour sur place : le jour n'est jamais supprimé avant d'avoir ses nouveaux horaires
                    calcule.setId(existant.getId());
                    calcule.setMosqueId(existant.getMosqueId());
                    dao.update(calcule);
                } else {
                    dao.save(calcule);
                }
                ajoutes++;
            }
            return ajoutes;
        } catch (RuntimeException e) {
            System.err.println("Calcul automatique des horaires impossible : " + e.getMessage());
            return 0;
        }
    }
}
