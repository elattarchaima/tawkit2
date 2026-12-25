package com.tawkit.service;

import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.OptionsDAO;
import com.tawkit.dao.PrayerDAO;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import com.tawkit.model.PrayerType;
import com.tawkit.util.CalculPrieres;
import com.tawkit.util.Json;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntConsumer;
import javax.swing.SwingUtilities;

/**
 * Horaires pris sur Internet (API Aladhan) quand la connexion marche.
 *
 * Ordre suivi par l'application :
 *  1. les horaires sont d'abord calculés sur l'ordinateur (HorairesAutomatiques) : l'écran en a toujours ;
 *  2. puis, en arrière-plan, l'application demande les horaires à l'API pour la même ville et la même méthode ;
 *  3. si la réponse arrive et paraît juste, elle remplace les jours calculés (source INTERNET) ;
 *  4. sans connexion (ou réponse fausse), rien ne change : les horaires calculés restent.
 * Les jours saisis ou corrigés à la main ne sont jamais remplacés.
 */
public final class HorairesInternet {

    /** Ce qui s'est passé lors de la dernière demande. */
    public enum Etat { JAMAIS, INTERNET, SANS_CONNEXION }

    /** Téléchargement d'une adresse (remplacé dans les tests). */
    interface Telechargement {
        String lire(String url) throws IOException, InterruptedException;
    }

    static final String API = "https://api.aladhan.com/v1/calendar/";
    /** Écart maximum accepté entre l'API et le calcul : au-delà, la réponse est jugée fausse. */
    static final int ECART_MAX_MINUTES = 20;

    static Telechargement telechargement = HorairesInternet::telechargerHttp;
    private static final AtomicBoolean EN_COURS = new AtomicBoolean();
    private static volatile Etat dernierEtat = Etat.JAMAIS;

    private HorairesInternet() {
    }

    public static Etat dernierEtat() {
        return dernierEtat;
    }

    /**
     * Lance la mise à jour dans un fil séparé (l'écran ne se bloque pas pendant l'attente du réseau).
     * Ensuite, {@code apres} reçoit sur le fil de Swing le nombre de jours mis à jour, ou -1 sans connexion.
     */
    public static void actualiserEnArrierePlan(int jours, IntConsumer apres) {
        if (!EN_COURS.compareAndSet(false, true)) {
            return;   // une mise à jour est déjà en cours
        }
        Thread t = new Thread(() -> {
            int n;
            try {
                n = actualiser(jours);
            } finally {
                EN_COURS.set(false);
            }
            if (apres != null) {
                int resultat = n;
                SwingUtilities.invokeLater(() -> apres.accept(resultat));
            }
        }, "horaires-internet");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Prend les horaires sur Internet pour les {@code jours} à venir (appel bloquant).
     *
     * @return nombre de jours mis à jour, 0 si l'option est désactivée, -1 sans connexion ou réponse fausse
     */
    public static int actualiser(int jours) {
        try {
            OptionsTawkit o = OptionsTawkit.depuis(new OptionsDAO().lireTout());
            if (!o.isCalculAuto() || !o.isHorairesInternet()) {
                return 0;
            }
            HorairesAutomatiques.Lieu lieu = HorairesAutomatiques.lieu(o, new MosqueDAO().find());
            if (lieu == null) {
                return 0;
            }
            CalculPrieres.Methode methode = CalculPrieres.Methode.depuis(o.getMethodeCalcul());
            ZoneId zone = ZoneId.systemDefault();
            LocalDate debut = LocalDate.now(zone);
            LocalDate fin = debut.plusDays(jours - 1L);

            // 1) Télécharger les mois concernés
            Map<LocalDate, PrayerSchedule> api = new HashMap<>();
            for (YearMonth m = YearMonth.from(debut); !m.isAfter(YearMonth.from(fin)); m = m.plusMonths(1)) {
                String json = telechargement.lire(adresse(m, lieu, methode, o.isAsrHanafi(), zone));
                for (PrayerSchedule s : lireReponse(json)) {
                    api.put(s.getDate(), s);
                }
            }

            // 2) Vérifier toute la réponse avant d'écrire quoi que ce soit
            for (LocalDate j = debut; !j.isAfter(fin); j = j.plusDays(1)) {
                PrayerSchedule s = api.get(j);
                if (s == null) {
                    throw new IllegalArgumentException("jour absent de la réponse : " + j);
                }
                PrayerSchedule calcule = CalculPrieres.calculer(j, lieu.latitude(), lieu.longitude(), zone,
                        methode, o.isAsrHanafi());
                if (!coherent(s, calcule)) {
                    throw new IllegalArgumentException("horaires trop différents du calcul le " + j);
                }
            }

            // 3) Remplacer les jours automatiques (jamais ceux saisis ou corrigés à la main)
            PrayerDAO dao = new PrayerDAO();
            int misAJour = 0;
            for (LocalDate j = debut; !j.isAfter(fin); j = j.plusDays(1)) {
                PrayerSchedule nouveau = api.get(j);
                PrayerSchedule existant = dao.findByDate(j);
                if (existant != null) {
                    boolean automatique = existant.getSource() == PrayerSource.CALCULATED
                            || existant.getSource() == PrayerSource.INTERNET;
                    if (!automatique || (existant.getSource() == PrayerSource.INTERNET && memesHoraires(existant, nouveau))) {
                        continue;
                    }
                    // Mise à jour sur place : jamais de jour supprimé puis manquant si l'écriture échoue
                    nouveau.setId(existant.getId());
                    nouveau.setMosqueId(existant.getMosqueId());
                    dao.update(nouveau);
                } else {
                    dao.save(nouveau);
                }
                misAJour++;
            }
            dernierEtat = Etat.INTERNET;
            return misAJour;
        } catch (IOException | IllegalArgumentException | java.time.DateTimeException e) {
            System.err.println("Horaires Internet indisponibles, on garde le calcul : " + e);
            dernierEtat = Etat.SANS_CONNEXION;
            return -1;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            dernierEtat = Etat.SANS_CONNEXION;
            return -1;
        } catch (RuntimeException e) {
            System.err.println("Horaires Internet : erreur inattendue, on garde le calcul : " + e);
            dernierEtat = Etat.SANS_CONNEXION;
            return -1;
        }
    }

    /** Adresse de l'API pour un mois : mêmes coordonnées, mêmes angles et mêmes précautions que le calcul. */
    static String adresse(YearMonth mois, HorairesAutomatiques.Lieu lieu, CalculPrieres.Methode methode,
                          boolean asrHanafi, ZoneId zone) {
        return API + mois.getYear() + "/" + mois.getMonthValue()
                + "?latitude=" + String.format(Locale.ROOT, "%.4f", lieu.latitude())
                + "&longitude=" + String.format(Locale.ROOT, "%.4f", lieu.longitude())
                + "&method=99"
                + "&methodSettings=" + encoder(methode.reglagesApi())
                + "&tune=" + encoder(methode.ajustementsApi())
                + "&school=" + (asrHanafi ? 1 : 0)
                + "&timezonestring=" + encoder(zone.getId());
    }

    /** Lit la réponse de l'API (un mois) : une journée par élément de « data ». */
    static List<PrayerSchedule> lireReponse(String json) {
        Map<String, Object> racine = Json.objet(Json.lire(json));
        Object code = racine.get("code");
        if (!(code instanceof Double d) || d.intValue() != 200) {
            throw new IllegalArgumentException("réponse de l'API en erreur : " + code);
        }
        DateTimeFormatter formatDate = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        return Json.tableau(racine.get("data")).stream().map(element -> {
            Map<String, Object> jour = Json.objet(element);
            Map<String, Object> t = Json.objet(jour.get("timings"));
            Map<String, Object> date = Json.objet(Json.objet(jour.get("date")).get("gregorian"));
            LocalDate jourDate = LocalDate.parse(String.valueOf(date.get("date")), formatDate);
            PrayerSchedule s = new PrayerSchedule(jourDate, heure(t, "Fajr"), heure(t, "Dhuhr"), heure(t, "Asr"),
                    heure(t, "Maghrib"), heure(t, "Isha"), PrayerSource.INTERNET);
            s.setSunrise(heure(t, "Sunrise"));
            return s;
        }).toList();
    }

    /** « 06:44 (+01) » → 06:44 */
    private static LocalTime heure(Map<String, Object> timings, String nom) {
        Object v = timings.get(nom);
        if (v == null) {
            throw new IllegalArgumentException("horaire absent : " + nom);
        }
        String texte = v.toString().trim();
        return LocalTime.parse(texte.length() >= 5 ? texte.substring(0, 5) : texte);
    }

    /** Vrai si chaque prière de l'API est à moins de 20 minutes du calcul (sinon la réponse est fausse). */
    static boolean coherent(PrayerSchedule api, PrayerSchedule calcule) {
        for (PrayerType p : PrayerType.values()) {
            long ecart = Math.abs(Duration.between(calcule.getPrayerTime(p), api.getPrayerTime(p)).toMinutes());
            if (ecart > ECART_MAX_MINUTES) {
                return false;
            }
        }
        return api.validateTimes();
    }

    private static boolean memesHoraires(PrayerSchedule a, PrayerSchedule b) {
        for (PrayerType p : PrayerType.values()) {
            if (!a.getPrayerTime(p).equals(b.getPrayerTime(p))) {
                return false;
            }
        }
        return java.util.Objects.equals(a.getSunrise(), b.getSunrise());
    }

    private static String encoder(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String telechargerHttp(String url) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json")
                .header("User-Agent", "TawkitDesktop")
                .GET().build();
        HttpResponse<String> r = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (r.statusCode() != 200) {
            throw new IOException("HTTP " + r.statusCode());
        }
        return r.body();
    }
}
