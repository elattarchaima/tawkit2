package com.tawkit.controller;

import com.tawkit.dao.MessageDAO;
import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.OptionsDAO;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.service.HorairesEffectifs;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import com.tawkit.dao.PrayerDAO;
import com.tawkit.dao.SettingsDAO;
import com.tawkit.model.AppSettings;
import com.tawkit.model.DisplaySettings;
import com.tawkit.model.Message;
import com.tawkit.model.MessageType;
import com.tawkit.model.Mosque;
import com.tawkit.model.NextPrayer;
import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerType;
import com.tawkit.service.PrayerService;
import com.tawkit.util.ArabicDateHelper;
import com.tawkit.util.I18n;
import com.tawkit.util.TexteBilingue;
import com.tawkit.util.HijriDateHelper;
import com.tawkit.view.DisplayFrame;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import com.tawkit.util.Son;
import javax.swing.Timer;

/**
 * Contrôleur de l'écran des fidèles (modèle MVC : la vue est DisplayFrame).
 * Chaque seconde (tick) : lit les horaires du jour dans SQLite, choisit la phase à afficher
 * (normal, adhan, attente de l'iqama, prière, adhkar), joue l'adhan et met à jour la vue.
 */
public class DisplayController {

    /** Durée pendant laquelle l'écran bascule en mode « Prière en cours » après l'heure de la prière. */
    public static final Duration PRAYER_MODE_DURATION = Duration.ofMinutes(10);

    private static final List<String> PRAYER_NAMES = List.of("Fajr", "Dohr", "Asr", "Maghrib", "Icha");
    private static final DateTimeFormatter CLOCK_24H = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter CLOCK_12H = DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.FRENCH);
    private static final DateTimeFormatter TIME_24H = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_12H = DateTimeFormatter.ofPattern("hh:mm a", Locale.FRENCH);
    private static final DateTimeFormatter DATE_COMPLET =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);
    private static final DateTimeFormatter DATE_SANS_JOUR =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);
    private static final DateTimeFormatter JOUR_SEUL =
            DateTimeFormatter.ofPattern("EEEE", Locale.FRENCH);

    private final DisplayFrame view;
    private final Clock clock;
    private final boolean useMosqueTimezone;
    private final PrayerDAO prayerDAO;
    private final MosqueDAO mosqueDAO;
    private final MessageDAO messageDAO;
    private final SettingsDAO settingsDAO;

    private Mosque mosque;
    private DisplaySettings displaySettings = new DisplaySettings();
    private AppSettings appSettings = new AppSettings();
    private List<Message> messages = List.of();
    private int messageIndex = 0;

    private final OptionsDAO optionsDAO = new OptionsDAO();
    private OptionsTawkit options = new OptionsTawkit();
    private List<Message> adhkar = List.of();          // messages de type DHIKR, affichés après la prière
    private Son son;
    private Son sonFajr;
    private Son sonEnCours;            // adhan en train d'être joué, ou null
    private PrayerType typeEnCours = PrayerType.DOHR;   // prière de l'adhan joué (pour son nom à l'écran)
    private LocalDate jourCalcule;     // dernier jour où les horaires automatiques ont été vérifiés
    /** Dernier adhan joué (date-prière), commun à tous les écrans : un écran reconstruit ne le rejoue pas. */
    private static String dernierSon = "";

    private Timer minuterieHorloge;
    private Timer minuterieMessages;

    public DisplayController(DisplayFrame view) {
        this(view, Clock.systemDefaultZone(), true,
                new PrayerDAO(), new MosqueDAO(), new MessageDAO(), new SettingsDAO());
    }

    public DisplayController(DisplayFrame view, Clock clock) {
        this(view, clock, false,
                new PrayerDAO(), new MosqueDAO(), new MessageDAO(), new SettingsDAO());
    }

    public DisplayController(DisplayFrame view, Clock clock,
                             PrayerDAO prayerDAO, MosqueDAO mosqueDAO,
                             MessageDAO messageDAO, SettingsDAO settingsDAO) {
        this(view, clock, false, prayerDAO, mosqueDAO, messageDAO, settingsDAO);
    }

    private DisplayController(DisplayFrame view, Clock clock, boolean useMosqueTimezone,
                              PrayerDAO prayerDAO, MosqueDAO mosqueDAO,
                              MessageDAO messageDAO, SettingsDAO settingsDAO) {
        this.view = view;
        this.clock = clock;
        this.useMosqueTimezone = useMosqueTimezone;
        this.prayerDAO = new CachedPrayerDAO(prayerDAO);
        this.mosqueDAO = mosqueDAO;
        this.messageDAO = messageDAO;
        this.settingsDAO = settingsDAO;
        view.setActionsAdhan(this::arreterAdhan, this::changerVolume);
        view.setOnCommencerPriere(this::commencerPriere);
    }

    /** Démarre les mises à jour périodiques et charge toutes les données depuis la base. */
    public void start() {
        stop();
        verifierHorairesAutomatiques(LocalDate.now(resolveZoneId()));
        refresh();

        minuterieHorloge = new Timer(1000, e -> tick());   // une fois par seconde
        minuterieHorloge.start();
    }

    /** Recharge la mosquée, les réglages, les messages actifs et les horaires sans redémarrage (EF-T04). */
    public void refresh() {
        mosque = mosqueDAO.find();
        displaySettings = settingsDAO.loadDisplaySettings();
        appSettings = settingsDAO.loadAppSettings();
        options = OptionsTawkit.depuis(optionsDAO.lireTout());
        List<Message> actifs = messageDAO.findActive();   // uniquement les messages actifs (RG-07)
        messages = actifs.stream().filter(m -> m.getType() != MessageType.DHIKR).toList();
        adhkar = actifs.stream().filter(m -> m.getType() == MessageType.DHIKR).toList();
        view.setTicker(options.isBandeauDefilant());
        chargerSon();
        messageIndex = 0;
        ((CachedPrayerDAO) prayerDAO).vider();

        view.applyDisplaySettings(displaySettings);
        view.setMosque(formatMosque(mosque), displaySettings.isShowMosqueName());
        String ville = mosque == null ? "" : mosque.getCity();
        view.setArabe(I18n.droiteAGauche());
        view.setVille(ville, com.tawkit.util.Villes.nomArabe(ville));

        configureMessageRotation();
        showCurrentMessage();
        tick();
    }

    /** Arrête les minuteries lors d'un changement d'écran ou à la fermeture. */
    public void stop() {
        arreterAdhan();
        view.arreter();
        if (minuterieHorloge != null) {
            minuterieHorloge.stop();
            minuterieHorloge = null;
        }
        if (minuterieMessages != null) {
            minuterieMessages.stop();
            minuterieMessages = null;
        }
    }

    private void configureMessageRotation() {
        if (minuterieMessages != null) {
            minuterieMessages.stop();
            minuterieMessages = null;
        }
        if (displaySettings.isShowMessages() && messages.size() > 1) {
            int duree = Math.max(5, displaySettings.getMessageDuration());
            minuterieMessages = new Timer(duree * 1000, e -> {
                messageIndex = (messageIndex + 1) % messages.size();
                showCurrentMessage();
            });
            minuterieMessages.start();
        }
    }

    private void showCurrentMessage() {
        if (!displaySettings.isShowMessages() || messages.isEmpty()) {
            view.setMessage(null, null, false);   // EF-D25 : zone masquée
            return;
        }
        Message m = messages.get(messageIndex);
        view.setMessage(typeLabel(m.getType()), m, true);
    }

    /** Prière dont on attend l'iqama en ce moment (indice 0 à 4), ou -1. */
    private int enAttenteIqama = -1;
    /** Dernière tentative de calcul des jours manquants (au plus une par minute). */
    private Instant rattrapage;
    /** Iqamas commencées plus tôt avec le bouton « Commencer la prière » (clé : date-prière). */
    private final java.util.Map<String, ZonedDateTime> iqamasAvancees = new java.util.HashMap<>();

    private void tick() {
        enAttenteIqama = -1;
        ZoneId zone = resolveZoneId();
        Instant nowInstant = clock.instant();
        ZonedDateTime now = nowInstant.atZone(zone);
        LocalDate today = now.toLocalDate();
        if (!today.equals(jourCalcule)) {
            verifierHorairesAutomatiques(today);   // nouveau jour (minuit) : horaires des jours suivants
        }

        boolean use12h = "12h".equalsIgnoreCase(appSettings.getTimeFormat());
        DateTimeFormatter clockFmt = use12h ? CLOCK_12H.withLocale(I18n.locale()) : CLOCK_24H;
        DateTimeFormatter timeFmt = use12h ? TIME_12H.withLocale(I18n.locale()) : TIME_24H;

        String clockText = now.format(clockFmt);
        view.setClock(clockText);

        String gregorianText = formatGregorian(today,
                displaySettings.isShowWeekday(), displaySettings.isShowGregorianDate());
        boolean showGreg = displaySettings.isShowWeekday() || displaySettings.isShowGregorianDate();

        LocalDate hijriBase = today.plusDays(appSettings.getHijriOffset());
        String hijriText;
        try {
            hijriText = HijriDateHelper.toHijriDate(hijriBase);
        } catch (IllegalArgumentException e) {
            hijriText = "";   // date hors calendrier : on masque la date hégirienne (EF-T02)
        }
        view.setDates(gregorianText, showGreg, hijriText, displaySettings.isShowHijriDate());
        // Une seule langue à l'écran : la date en arabe seulement si l'application est en arabe
        view.setArabicDates(!I18n.droiteAGauche() ? "" : ArabicDateHelper.ligne(today, hijriBase,
                displaySettings.isShowWeekday(), displaySettings.isShowGregorianDate(),
                displaySettings.isShowHijriDate() && !hijriText.isEmpty()));

        PrayerSchedule todaySchedule = prayerDAO.findByDate(today);   // horaires corrigés (HorairesEffectifs)
        boolean horairesValides = todaySchedule != null && todaySchedule.validateTimes();
        boolean joumoua = today.getDayOfWeek() == DayOfWeek.FRIDAY && options.getHeureJoumoua() != null;

        // 6 cartes : Fajr, Chourouk, Dohr (ou Joumou'a le vendredi), Asr, Maghrib, Icha
        List<String> noms = List.of(I18n.t("priere.FAJR"), I18n.t("priere.CHOUROUK"),
                I18n.t(joumoua ? "priere.JOUMOUA" : "priere.DOHR"), I18n.t("priere.ASR"),
                I18n.t("priere.MAGHRIB"), I18n.t("priere.ICHA"));
        if (horairesValides) {
            view.showPrayers(noms, List.of(
                    todaySchedule.getFajr().format(timeFmt),
                    todaySchedule.getSunrise() == null ? "--:--" : todaySchedule.getSunrise().format(timeFmt),
                    todaySchedule.getDohr().format(timeFmt),
                    todaySchedule.getAsr().format(timeFmt),
                    todaySchedule.getMaghrib().format(timeFmt),
                    todaySchedule.getIcha().format(timeFmt)));
        } else {
            view.showPrayers(noms, List.of("--:--", "--:--", "--:--", "--:--", "--:--", "--:--"));
        }
        view.setChouroukVisible(options.isAfficherChourouk() && horairesValides && todaySchedule.getSunrise() != null);
        List<String> iqamas = new ArrayList<>();
        for (int carte = 0; carte < 6; carte++) {
            int priere = carte == 0 ? 0 : carte - 1;
            iqamas.add(carte == DisplayFrame.CARTE_CHOUROUK || !options.isAfficherIqama()
                    ? "" : options.getIqama(priere) + "’");
        }
        view.setIqamaTexts(iqamas);

        if (!horairesValides && reparerAujourdhui(todaySchedule, now.toInstant())) {
            return;                                   // horaires du jour calculés : l'écran est redessiné
        }
        if (!horairesValides) {
            view.hideBlackMode();
            view.showNormalMode();
            view.setNext(I18n.t("d.aucunHoraire"), "--:--", displaySettings.isShowCountdown());
            view.setNextArabic("");
            view.highlight(-1);
            return;
        }

        jouerSonSiAdhan(todaySchedule, now, zone);

        // Dernière prière commencée : adhan → attente de l'iqama → prière → adhkar → affichage normal
        for (int i = 4; i >= 0; i--) {
            PrayerType type = PrayerType.values()[i];
            LocalTime heure = todaySchedule.getPrayerTime(type);
            ZonedDateTime adhan = ZonedDateTime.of(today, heure, zone);
            if (now.isBefore(adhan)) {
                continue;
            }
            ZonedDateTime iqama = adhan.plusMinutes(options.getIqama(i));
            // L'imam a commencé avant l'heure prévue : l'iqama devient l'instant du clic
            ZonedDateTime avancee = iqamasAvancees.get(today + "-" + i);
            if (avancee != null && !avancee.isBefore(adhan) && avancee.isBefore(iqama)) {
                iqama = avancee;
            }
            ZonedDateTime finPriere = iqama.plusMinutes(options.getDureePriere(i));
            boolean avecAdhkar = options.isAdhkarActifs() && !adhkar.isEmpty();
            ZonedDateTime finAdhkar = finPriere.plusMinutes(avecAdhkar ? options.getDureeAdhkar() : 0);

            if (now.isBefore(iqama)) {
                afficherAttenteIqama(type, joumoua, Duration.between(now, iqama), clockText);
                return;
            }
            if (now.isBefore(finPriere)) {
                if (options.getModePriere() == OptionsTawkit.ModePriere.AUCUN) {
                    break;
                }
                afficherPriere(type, joumoua, heure, now, finPriere, options.getDureePriere(i), clockText, timeFmt);
                return;
            }
            if (now.isBefore(finAdhkar)) {
                afficherAdhkar(type, now, finPriere, finAdhkar, clockText);
                return;
            }
            break;
        }

        view.hideBlackMode();
        view.showNormalMode();
        PrayerService prayerService = new PrayerService(prayerDAO, zone);
        updateNextPrayer(prayerService, nowInstant, today, todaySchedule, joumoua);
    }

    /**
     * Bouton « Commencer la prière » pendant l'attente de l'iqama : la prière commence maintenant.
     * L'écran passe tout de suite à « Prière en cours » (puis aux adhkar comme d'habitude).
     */
    void commencerPriere() {
        if (enAttenteIqama < 0) {
            return;
        }
        ZonedDateTime maintenant = clock.instant().atZone(resolveZoneId());
        iqamasAvancees.put(maintenant.toLocalDate() + "-" + enAttenteIqama, maintenant);
        arreterAdhan();
        tick();
    }

    /** Entre l'adhan et l'iqama : écran « Temps restant avant l'iqama » avec un grand compte à rebours. */
    private void afficherAttenteIqama(PrayerType type, boolean joumoua, Duration reste, String clockText) {
        enAttenteIqama = type.ordinal();
        view.hideBlackMode();
        String cle = type == PrayerType.DOHR && joumoua ? "JOUMOUA" : type.name();
        // L'invocation après l'adhan (« اللهم رب هذه الدعوة التامة… ») s'affiche pendant l'attente de l'iqama
        view.showIqamaMode(clockText, I18n.t("iq." + cle), I18n.t("d.iqamaReste"), formatMinutesSeconds(reste),
                I18n.t("d.duaAdhan"), I18n.t("d.source", TexteBilingue.source("Sahih al-Bukhari")));
        view.highlight(carte(type));
    }

    /** Pendant la prière : écran noir (avec ou sans l'heure) ou cadre avec une invocation. */
    private void afficherPriere(PrayerType type, boolean joumoua, LocalTime heure, ZonedDateTime now,
                                ZonedDateTime fin, int dureeMinutes, String clockText, DateTimeFormatter timeFmt) {
        if (options.getModePriere() == OptionsTawkit.ModePriere.ECRAN_NOIR) {
            view.showBlackMode(options.isHorlogeEcranNoir() ? now.format(timeFmt) : "");
            return;
        }
        view.hideBlackMode();
        Duration reste = Duration.between(now, fin);
        long totalMs = Duration.ofMinutes(dureeMinutes).toMillis();
        double progress = totalMs == 0 ? 1.0 : (totalMs - Math.max(0, reste.toMillis())) / (double) totalMs;
        String title = I18n.t("d.priereTitre", prayerLabel(type, joumoua), prayerArabicLabel(type),
                heure.format(timeFmt));
        // Pendant la prière : l'heure, la prière et le temps restant (l'invocation est avant, pendant l'attente de l'iqama)
        view.showPrayerMode(clockText, title, "", "",
                I18n.t("d.priereRetour", formatMinutesSeconds(reste)), progress);
        view.highlight(carte(type));
    }

    /** Après la prière : les adhkar défilent (un toutes les « durée des messages » secondes). */
    private void afficherAdhkar(PrayerType type, ZonedDateTime now, ZonedDateTime debut, ZonedDateTime fin,
                                String clockText) {
        view.hideBlackMode();
        int pas = Math.max(10, displaySettings.getMessageDuration());
        long ecoule = Math.max(0, Duration.between(debut, now).getSeconds());
        Message dhikr = adhkar.get((int) ((ecoule / pas) % adhkar.size()));
        // Une seule langue : le dhikr en arabe, ou sa traduction, puis sa source
        String texte = TexteBilingue.pourLangue(dhikr.getText());
        String source = dhikr.getSource() == null || dhikr.getSource().isBlank()
                ? "" : I18n.t("d.source", TexteBilingue.source(dhikr.getSource()));
        Duration reste = Duration.between(now, fin);
        long totalMs = Duration.between(debut, fin).toMillis();
        double progress = totalMs == 0 ? 1.0 : (totalMs - Math.max(0, reste.toMillis())) / (double) totalMs;
        view.showPrayerMode(clockText, I18n.t("d.adhkarTitre"), texte, source,
                I18n.t("d.retour", formatMinutesSeconds(reste)), progress);
        view.highlight(carte(type));
    }

    private void updateNextPrayer(PrayerService prayerService, Instant nowInstant, LocalDate today,
                                  PrayerSchedule todaySchedule, boolean joumoua) {
        try {
            NextPrayer next = prayerService.getNextPrayer(nowInstant);
            PrayerType type = PrayerType.valueOf(next.getPrayerName());
            boolean tomorrow = next.getDateTime().toLocalDate().isAfter(today);
            boolean joumouaProchaine = type == PrayerType.DOHR && !tomorrow && joumoua;

            String nom = I18n.droiteAGauche() ? prayerArabicPour(type, joumouaProchaine) : prayerLabel(type, joumouaProchaine);
            String label = I18n.t("d.prochaine", nom) + (tomorrow ? " " + I18n.t("d.demain") : "");
            view.setNext(label, formatDuration(next.getRemainingTime()), displaySettings.isShowCountdown());
            view.setNextArabic("");
            view.highlight(carte(type));
        } catch (PrayerService.PrayerServiceException e) {
            // Horaires de demain absents : on les calcule tout de suite (au plus une fois par minute)
            if (rattrapage == null || Duration.between(rattrapage, nowInstant).toSeconds() >= 60) {
                rattrapage = nowInstant;
                if (com.tawkit.service.HorairesAutomatiques.garantir(31) > 0) {
                    ((CachedPrayerDAO) prayerDAO).vider();
                    javax.swing.SwingUtilities.invokeLater(this::tick);
                    return;
                }
            }
            // Après Icha lorsque l'horaire du lendemain n'est pas encore saisi (EF-D18)
            view.setNext(I18n.t("d.demainAbsent"), "--:--", displaySettings.isShowCountdown());
            view.setNextArabic("");
            view.highlight(0);
        }
    }

    /** Indice de la carte d'une prière (la carte 1 est le Chourouk). */
    private static int carte(PrayerType type) {
        return type.ordinal() == 0 ? 0 : type.ordinal() + 1;
    }

    // ---------- Alerte sonore à l'heure de l'adhan ----------

    /** Fichiers de l'adhan (général et Fajr) ; gardés tels quels s'ils n'ont pas changé. */
    private void chargerSon() {
        // Fichier choisi dans « Son de l'adhan », sinon l'adhan fourni avec l'application (sons/adhan.mp3)
        String general = options.getFichierSon().isBlank() ? Son.adhanFourni("adhan") : options.getFichierSon();
        String duFajr = options.getFichierSonFajr().isBlank() ? Son.adhanFourni("adhan-fajr") : options.getFichierSonFajr();
        son = charger(son, options.isSonActif() ? general : "");
        sonFajr = charger(sonFajr, options.isSonActif() ? duFajr : "");
        if (sonEnCours != null) {
            sonEnCours.setVolume(options.getVolume());
        }
    }

    private Son charger(Son actuel, String chemin) {
        if (chemin == null || chemin.isBlank()) {
            if (actuel != null && actuel != sonEnCours) {
                actuel.fermer();
            }
            return null;
        }
        java.nio.file.Path fichier = java.nio.file.Path.of(chemin);
        if (actuel != null && actuel.fichier().equals(fichier)) {
            return actuel;
        }
        try {
            if (java.nio.file.Files.isRegularFile(fichier)) {
                return new Son(fichier);
            }
            System.err.println("Adhan : fichier introuvable " + fichier);
        } catch (java.io.IOException | RuntimeException e) {
            System.err.println("Adhan : fichier illisible (" + e.getMessage() + ")");
        }
        return null;
    }

    /** À l'heure de chaque prière (cochée dans « Son de l'adhan »), l'adhan est joué. */
    private void jouerSonSiAdhan(PrayerSchedule s, ZonedDateTime now, ZoneId zone) {
        if (son == null && sonFajr == null) {
            return;
        }
        PrayerType[] types = PrayerType.values();
        for (int i = 0; i < types.length; i++) {
            PrayerType type = types[i];
            ZonedDateTime adhan = ZonedDateTime.of(s.getDate(), s.getPrayerTime(type), zone);
            if (!now.isBefore(adhan) && now.isBefore(adhan.plusSeconds(30))) {
                String cle = s.getDate() + "-" + type;
                if (!cle.equals(dernierSon)) {
                    dernierSon = cle;
                    if (options.isSonPriere(i)) {
                        typeEnCours = type;
                        jouerAdhan(type == PrayerType.FAJR && sonFajr != null ? sonFajr : son, prayerLabel(type));
                    }
                }
            }
        }
    }

    private void jouerAdhan(Son lecteur, String priere) {
        if (lecteur == null) {
            return;
        }
        arreterAdhan();
        suivre(lecteur);
        try {
            lecteur.jouer();
            view.montrerAdhan(I18n.t("adhan.enCours", priere), options.getVolume());
        } catch (RuntimeException e) {
            System.err.println("Adhan impossible : " + e.getMessage());
        }
    }

    /** Ce contrôleur devient responsable de l'adhan joué (fin de lecture → la barre se cache). */
    private void suivre(Son lecteur) {
        sonEnCours = lecteur;
        lecteur.setVolume(options.getVolume());
        lecteur.setQuandTermine(() -> javax.swing.SwingUtilities.invokeLater(() -> {
            if (sonEnCours == lecteur && !lecteur.enCours()) {
                sonEnCours = null;
                view.cacherAdhan();
            }
        }));
    }

    /**
     * L'écran va être reconstruit (changement de langue…) : on rend l'adhan en cours SANS l'arrêter,
     * pour que le nouvel écran le reprenne. Null si aucun adhan n'est joué.
     */
    public Son detacherAdhan() {
        Son s = sonEnCours;
        if (s == null || !s.enCours()) {
            return null;
        }
        sonEnCours = null;
        s.setQuandTermine(null);
        view.cacherAdhan();
        return s;
    }

    /** Reprend un adhan déjà en train d'être joué (il continue, la barre ■ − + revient). */
    public void reprendreAdhan(Son lecteur, PrayerType type) {
        if (lecteur == null || !lecteur.enCours()) {
            return;
        }
        typeEnCours = type;
        suivre(lecteur);
        view.montrerAdhan(I18n.t("adhan.enCours", prayerLabel(type)), options.getVolume());
    }

    public PrayerType typeAdhan() {
        return typeEnCours;
    }

    /** Joue l'adhan tout de suite (bouton « Écouter » ou test). */
    public void jouerAdhanMaintenant() {
        typeEnCours = PrayerType.DOHR;
        jouerAdhan(son != null ? son : sonFajr, prayerLabel(PrayerType.DOHR));
    }

    /** Arrête l'adhan (bouton ■ de l'écran, touche Espace ou Échap). */
    public void arreterAdhan() {
        Son s = sonEnCours;
        sonEnCours = null;
        if (s != null) {
            s.arreter();
        }
        view.cacherAdhan();
    }

    public boolean adhanEnCours() {
        return sonEnCours != null && sonEnCours.enCours();
    }

    /** Monte ou baisse le volume pendant l'adhan ; le réglage est gardé pour les prochains adhans. */
    public void changerVolume(int pas) {
        int volume = Math.max(0, Math.min(100, options.getVolume() + pas));
        options.setVolume(volume);
        OptionsTawkit enregistre = OptionsTawkit.depuis(optionsDAO.lireTout());
        enregistre.setVolume(volume);
        optionsDAO.enregistrer(enregistre.versMap());
        if (sonEnCours != null) {
            sonEnCours.setVolume(volume);
        }
        view.majVolumeAdhan(volume);
    }

    /**
     * Horaires du jour absents ou incohérents : on essaie de les recalculer (au plus une fois par minute).
     * Retourne vrai si de nouveaux horaires ont été enregistrés (l'écran est alors redessiné).
     */
    private boolean reparerAujourdhui(PrayerSchedule jour, Instant maintenant) {
        if (rattrapage != null && Duration.between(rattrapage, maintenant).toSeconds() < 60) {
            return false;
        }
        rattrapage = maintenant;
        boolean automatique = jour == null || jour.getSource() == com.tawkit.model.PrayerSource.CALCULATED
                || jour.getSource() == com.tawkit.model.PrayerSource.INTERNET;
        if (!automatique) {
            return false;                             // jour saisi à la main : on n'y touche pas
        }
        int n = jour == null ? com.tawkit.service.HorairesAutomatiques.garantir(31)
                : com.tawkit.service.HorairesAutomatiques.recalculer(31);
        if (n > 0) {
            ((CachedPrayerDAO) prayerDAO).vider();
            javax.swing.SwingUtilities.invokeLater(this::refresh);
            return true;
        }
        return false;
    }

    /** Horaires automatiques : les 31 prochains jours sont calculés s'ils manquent (une fois par jour). */
    private void verifierHorairesAutomatiques(LocalDate aujourdhui) {
        jourCalcule = aujourdhui;
        if (com.tawkit.service.HorairesAutomatiques.garantir(31) > 0) {
            ((CachedPrayerDAO) prayerDAO).vider();
        }
        // Une fois par jour : position de l'ordinateur (si l'option est cochée), pour le bon lieu de calcul
        if (options.isLocalisationAuto()) {
            com.tawkit.service.Localisation.detecterEnArrierePlan(r -> {
                if (r.trouvee()) {
                    ((CachedPrayerDAO) prayerDAO).vider();
                    refresh();
                }
            });
        }
        // Une fois par jour : les horaires de l'API (si Internet marche) remplacent ceux calculés
        com.tawkit.service.HorairesInternet.actualiserEnArrierePlan(31, n -> {
            if (n > 0) {
                ((CachedPrayerDAO) prayerDAO).vider();
            }
        });
    }

    private ZoneId resolveZoneId() {
        if (useMosqueTimezone && mosque != null && mosque.getTimezone() != null && !mosque.getTimezone().isBlank()) {
            try {
                return ZoneId.of(mosque.getTimezone().trim());
            } catch (DateTimeException ignored) {
                // Fuseau invalide : on garde le fuseau du Clock
            }
        }
        return clock.getZone();
    }

    private static String formatMosque(Mosque mosque) {
        if (mosque == null || mosque.getName() == null) {
            return "";
        }
        String name = mosque.getName().trim();
        String city = mosque.getCity() == null ? "" : mosque.getCity().trim();
        if (I18n.droiteAGauche()) {
            city = com.tawkit.util.Villes.nomArabe(city);
        }
        return city.isEmpty() ? name : name + " · " + city;
    }

    private static String formatGregorian(LocalDate date, boolean showWeekday, boolean showDate) {
        String raw;
        if (showWeekday && showDate) {
            raw = date.format(DATE_COMPLET.withLocale(I18n.locale()));
        } else if (showWeekday) {
            raw = date.format(JOUR_SEUL.withLocale(I18n.locale()));
        } else if (showDate) {
            raw = date.format(DATE_SANS_JOUR.withLocale(I18n.locale()));
        } else {
            return "";
        }
        return raw.substring(0, 1).toUpperCase(I18n.locale()) + raw.substring(1);
    }

    private static String formatDuration(Duration duration) {
        long totalSeconds = Math.max(0, duration.getSeconds());
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    private static String formatMinutesSeconds(Duration duration) {
        long totalSeconds = Math.max(0, duration.getSeconds());
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private static String prayerLabel(PrayerType type, boolean joumoua) {
        return type == PrayerType.DOHR && joumoua ? I18n.t("priere.JOUMOUA") : prayerLabel(type);
    }

    /** « للظهر », « للعصر »… pour « المتبقي للظهر ». */
    private static String prayerArabicPour(PrayerType type, boolean joumoua) {
        if (type == PrayerType.DOHR && joumoua) {
            return "للجمعة";
        }
        return switch (type) {
            case FAJR -> "للفجر";
            case DOHR -> "للظهر";
            case ASR -> "للعصر";
            case MAGHRIB -> "للمغرب";
            case ICHA -> "للعشاء";
        };
    }

    private static String prayerLabel(PrayerType type) {
        return switch (type) {
            case FAJR -> I18n.t("priere.FAJR");
            case DOHR -> I18n.t("priere.DOHR");
            case ASR -> I18n.t("priere.ASR");
            case MAGHRIB -> I18n.t("priere.MAGHRIB");
            case ICHA -> I18n.t("priere.ICHA");
        };
    }

    private static String prayerArabicLabel(PrayerType type) {
        return switch (type) {
            case FAJR -> "صلاة الفجر";
            case DOHR -> "صلاة الظهر";
            case ASR -> "صلاة العصر";
            case MAGHRIB -> "صلاة المغرب";
            case ICHA -> "صلاة العشاء";
        };
    }

    /**
     * Garde en mémoire les horaires déjà lus : l'écran est rafraîchi chaque seconde,
     * mais la base n'est interrogée qu'une fois par date (cahier des charges, § 7.3).
     * Le cache est vidé à chaque refresh(), donc après chaque passage par l'administration (EF-T04).
     */
    private final class CachedPrayerDAO extends PrayerDAO {
        private final PrayerDAO source;
        private final java.util.Map<LocalDate, Optional<PrayerSchedule>> cache = new java.util.HashMap<>();

        CachedPrayerDAO(PrayerDAO source) {
            this.source = source;
        }

        void vider() {
            cache.clear();
        }

        @Override
        public PrayerSchedule findByDate(LocalDate date) {
            // Horaires saisis + corrections (heure d'été, ±minutes, Ramadan, Joumou'a)
            return cache.computeIfAbsent(date, d -> Optional.ofNullable(HorairesEffectifs.appliquer(
                    source.findByDate(d), options, appSettings.getHijriOffset()))).orElse(null);
        }
    }

    private static String typeLabel(MessageType type) {
        return I18n.t("type." + (type == null ? MessageType.ANNOUNCEMENT : type).name());
    }
}
