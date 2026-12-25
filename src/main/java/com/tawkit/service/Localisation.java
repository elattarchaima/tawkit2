package com.tawkit.service;

import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.OptionsDAO;
import com.tawkit.model.Mosque;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.util.Json;
import com.tawkit.util.Villes;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

/**
 * Détection de la position de l'ordinateur (ville, latitude, longitude, fuseau horaire)
 * à partir du service de localisation de Windows, puis éventuellement de l'adresse Internet (IP).
 *
 * Fonctionnement :
 *  1. on demande d'abord la position au service Windows, avec autorisation gérée par Windows ;
 *  2. sans position Windows, on tente les services IP uniquement comme estimation ;
 *  3. seule une position située au Maroc et proche d'une ville connue est retenue ;
 *  4. l'appelant confirme la ville avant son application.
 * Sans position utilisable, rien ne change : on garde la ville choisie.
 *
 * La date et l'heure, elles, viennent toujours de l'horloge de l'ordinateur ; on signale
 * seulement si le fuseau horaire de la position ne correspond pas à celui de l'ordinateur.
 */
public final class Localisation {

    /** Position trouvée : nom de ville, coordonnées et fuseau horaire (ex. « Africa/Casablanca »). */
    public record Position(String ville, double latitude, double longitude, String fuseau, String source) {
        public Position(String ville, double latitude, double longitude, String fuseau) {
            this(ville, latitude, longitude, fuseau, "IP");
        }
        public boolean estimationIp() {
            return "IP".equals(source);
        }
    }

    /** Résultat d'une détection, pour l'affichage. */
    public record Resultat(boolean trouvee, Position position, String villeRetenue, boolean fuseauDifferent) {
        static Resultat introuvable() {
            return new Resultat(false, null, "", false);
        }
    }

    /** Lecture d'une adresse (remplacée dans les tests). */
    interface Telechargement {
        String lire(String url) throws IOException, InterruptedException;
    }

    /** Services interrogés, dans l'ordre. */
    static final String[] SERVICES = {"https://ipwho.is/", "https://ipapi.co/json/"};
    /** Distance maximale pour reprendre une ville de la liste (sinon on garde les coordonnées exactes). */
    static final double DISTANCE_MAX_KM = 30;

    static Telechargement telechargement = Localisation::telechargerHttp;
    private static final AtomicBoolean EN_COURS = new AtomicBoolean();

    private Localisation() {
    }

    /**
     * Détecte la position dans un fil séparé (l'écran ne se bloque pas pendant l'attente du réseau),
     * l'applique, puis donne le résultat à {@code apres} sur le fil de Swing.
     */
    public static void detecterEnArrierePlan(Consumer<Resultat> apres) {
        if (!EN_COURS.compareAndSet(false, true)) {
            return;                                   // une détection est déjà en cours
        }
        Thread fil = new Thread(() -> {
            Resultat r;
            try {
                r = detecterSansAppliquer();
            } finally {
                EN_COURS.set(false);
            }
            if (apres != null) {
                Resultat resultat = r;
                SwingUtilities.invokeLater(() -> apres.accept(resultat));
            }
        }, "localisation");
        fil.setDaemon(true);
        fil.start();
    }

    /** Détecte la position puis, si elle a changé, met à jour le lieu de calcul et refait les horaires. */
    public static Resultat detecterEtAppliquer() {
        Position p = detecter();
        if (p == null) {
            return Resultat.introuvable();
        }
        Villes.Ville proche = villeLaPlusProche(p.latitude(), p.longitude());
        if (proche == null) {
            return Resultat.introuvable();
        }
        String villeRetenue = appliquer(p);
        return new Resultat(true, p, villeRetenue, fuseauDifferent(p.fuseau(), ZoneId.systemDefault()));
    }

    /** Détecte sans modifier les options ni les horaires ; utilisée aussi avant une confirmation. */
    public static Resultat detecterSansAppliquer() {
        Position p = detecter();
        if (p == null) {
            return Resultat.introuvable();
        }
        Villes.Ville proche = villeLaPlusProche(p.latitude(), p.longitude());
        if (proche == null) {
            return Resultat.introuvable();
        }
        return new Resultat(true, p, proche.nom(),
                fuseauDifferent(p.fuseau(), ZoneId.systemDefault()));
    }

    /** Windows en premier, puis les services IP comme estimation, sans modifier les réglages. */
    public static Position detecter() {
        Position windows = detecterWindows();
        if (windows != null && Villes.auMaroc(windows.latitude(), windows.longitude())) {
            Villes.Ville proche = villeLaPlusProche(windows.latitude(), windows.longitude());
            if (proche != null) {
                return new Position(proche.nom(), windows.latitude(), windows.longitude(), "", "WINDOWS");
            }
        }
        for (String service : SERVICES) {
            try {
                Position p = lireReponse(telechargement.lire(service));
                if (p != null && Villes.auMaroc(p.latitude(), p.longitude())
                        && villeLaPlusProche(p.latitude(), p.longitude()) != null) {
                    return p;
                }
            } catch (IOException | RuntimeException e) {
                System.err.println("Localisation impossible avec " + service + " : " + e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    /** Utilise le service Windows System.Device.Location ; aucune valeur n'est envoyée à un tiers. */
    static Position detecterWindows() {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("windows")) {
            return null;
        }
        String script = "Add-Type -AssemblyName System.Device; "
                + "$w=New-Object System.Device.Location.GeoCoordinateWatcher "
                + "([System.Device.Location.GeoPositionAccuracy]::High); "
                + "$started=$w.TryStart($true,10000); "
                + "if($started -and $w.Status -eq 'Ready' -and $w.Position.Location.IsUnknown -eq $false){"
                + "$p=$w.Position.Location; @{latitude=$p.Latitude;longitude=$p.Longitude}|ConvertTo-Json -Compress"
                + "}else{@{latitude=$null;longitude=$null}|ConvertTo-Json -Compress}; "
                + "if($w){$w.Stop()}";
        try {
            Process processus = new ProcessBuilder(
                    "powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                    "-Command", script)
                    .redirectErrorStream(true)
                    .start();
            if (!processus.waitFor(15, TimeUnit.SECONDS)) {
                processus.destroy();
                return null;
            }
            String sortie = new String(processus.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            Map<String, Object> r = Json.objet(Json.lire(sortie));
            Object lat = r.get("latitude");
            Object lon = r.get("longitude");
            if (lat instanceof Number nLat && lon instanceof Number nLon) {
                return new Position("", nLat.doubleValue(), nLon.doubleValue(),
                        ZoneId.systemDefault().getId(), "WINDOWS");
            }
        } catch (IOException | InterruptedException | RuntimeException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
        return null;
    }

    /**
     * Lit la réponse d'un des deux services (les noms des champs sont presque les mêmes).
     * ipwho.is : {"success":true,"city":"Fes","latitude":34.03,"longitude":-5.0,"timezone":{"id":"Africa/Casablanca"}}
     * ipapi.co : {"city":"Fes","latitude":34.03,"longitude":-5.0,"timezone":"Africa/Casablanca"}
     */
    static Position lireReponse(String json) {
        Map<String, Object> r = Json.objet(Json.lire(json));
        if (Boolean.FALSE.equals(r.get("success")) || r.containsKey("error") && Boolean.TRUE.equals(r.get("error"))) {
            return null;                              // le service n'a pas trouvé la position
        }
        if (!(r.get("latitude") instanceof Double lat) || !(r.get("longitude") instanceof Double lon)) {
            return null;
        }
        Object fuseau = r.get("timezone");
        String idFuseau = fuseau instanceof Map<?, ?> m ? String.valueOf(m.get("id"))
                : fuseau == null ? "" : String.valueOf(fuseau);
        String ville = r.get("city") == null ? "" : String.valueOf(r.get("city"));
        return new Position(ville, lat, lon, idFuseau, "IP");
    }

    /**
     * Enregistre la position comme lieu de calcul et ville de la mosquée, puis refait les horaires.
     *
     * @return le nom de la ville retenue (ville de la liste la plus proche, ou nom donné par le service)
     */
    public static String appliquer(Position p) {
        Villes.Ville proche = villeLaPlusProche(p.latitude(), p.longitude());
        if (proche == null || !Villes.auMaroc(p.latitude(), p.longitude())) {
            return "";
        }
        OptionsDAO optionsDAO = new OptionsDAO();
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        String nom = proche.nom();
        o.setCalculVille(nom);
        o.setLatitude("");
        o.setLongitude("");
        optionsDAO.enregistrer(o.versMap());

        Mosque mosque = new MosqueDAO().find();
        if (mosque != null && !nom.isBlank() && !nom.equalsIgnoreCase(mosque.getCity())) {
            mosque.setCity(nom);                      // le nom de la ville affiché à l'écran suit la position
            new MosqueDAO().update(mosque);
        }
        HorairesAutomatiques.recalculer(62);          // horaires calculés refaits (jours saisis à la main gardés)
        return nom;
    }

    /** Ville de la liste la plus proche des coordonnées, ou null si aucune n'est à moins de 30 km. */
    static Villes.Ville villeLaPlusProche(double lat, double lon) {
        Villes.Ville meilleure = null;
        double meilleureDistance = DISTANCE_MAX_KM;
        for (Villes.Ville v : Villes.toutes()) {
            double d = distanceKm(lat, lon, v.latitude(), v.longitude());
            if (d <= meilleureDistance) {
                meilleureDistance = d;
                meilleure = v;
            }
        }
        return meilleure;
    }

    /** Distance entre deux points sur la Terre (formule de haversine), en kilomètres. */
    static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double rayon = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * rayon * Math.asin(Math.sqrt(a));
    }

    /** Vrai si le fuseau de la position n'a pas, en ce moment, le même décalage que celui de l'ordinateur. */
    static boolean fuseauDifferent(String idFuseau, ZoneId ordinateur) {
        if (idFuseau == null || idFuseau.isBlank()) {
            return false;
        }
        try {
            Instant maintenant = Instant.now();
            ZoneOffset position = ZoneId.of(idFuseau).getRules().getOffset(maintenant);
            return !position.equals(ordinateur.getRules().getOffset(maintenant));
        } catch (java.time.DateTimeException e) {
            return false;                             // fuseau inconnu : on ne signale rien
        }
    }

    private static String telechargerHttp(String url) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(8))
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
