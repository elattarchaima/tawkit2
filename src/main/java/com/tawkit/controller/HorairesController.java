package com.tawkit.controller;

import com.tawkit.dao.PrayerDAO;
import com.tawkit.exception.ValidationException;
import com.tawkit.model.PrayerSchedule;
import com.tawkit.model.PrayerSource;
import com.tawkit.model.PrayerType;
import com.tawkit.util.I18n;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Pattern;
import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.OptionsDAO;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.service.HorairesAutomatiques;
import com.tawkit.service.HorairesInternet;
import com.tawkit.util.Villes;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;

/** Page « Horaires des prières » : saisie et modification des horaires, mois par mois. */
public class HorairesController extends OutilsPage.Colonne {

    private static final Pattern FORMAT_HEURE = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMAT_MOIS = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH);

    private final JLabel moisLabel = new JLabel("", SwingConstants.CENTER);
    private final Tableau<PrayerSchedule> table;
    private final OutilsPage.Champ datePicker = new OutilsPage.Champ(I18n.t("h.formatDate"), 9);
    private final OutilsPage.Champ fajrField = new OutilsPage.Champ("HH:MM", 5);
    private final OutilsPage.Champ chouroukField = new OutilsPage.Champ(I18n.t("horaires.09"), 5);
    private final OutilsPage.Champ dohrField = new OutilsPage.Champ("HH:MM", 5);
    private final OutilsPage.Champ asrField = new OutilsPage.Champ("HH:MM", 5);
    private final OutilsPage.Champ maghribField = new OutilsPage.Champ("HH:MM", 5);
    private final OutilsPage.Champ ichaField = new OutilsPage.Champ("HH:MM", 5);
    private final JTextArea messageLabel = OutilsPage.message();

    private final PrayerDAO prayerDAO = new PrayerDAO();
    private final OptionsDAO optionsDAO = new OptionsDAO();

    // ----- Calcul automatique -----
    private final JCheckBox autoCheck = OutilsPage.caseACocher(I18n.t("hc.actif"));
    private final JCheckBox internetCheck = OutilsPage.caseACocher(I18n.t("hc.internet"));
    // Détection de la position
    private final JCheckBox localisationCheck = OutilsPage.caseACocher(I18n.t("loc.auto"));
    private final JTextArea localisationMessage = OutilsPage.message();
    private final JComboBox<Object> villeCombo = new JComboBox<>();
    private final OutilsPage.Champ latitudeField = new OutilsPage.Champ("34.0209", 8);
    private final OutilsPage.Champ longitudeField = new OutilsPage.Champ("-6.8416", 8);
    // Ajouter une ville
    private final OutilsPage.Champ nomVilleField = new OutilsPage.Champ(I18n.t("hv.nomExemple"), 14);
    private final OutilsPage.Champ nomArabeField = new OutilsPage.Champ(I18n.t("hv.nomArExemple"), 14);
    private final OutilsPage.Champ latVilleField = new OutilsPage.Champ("ex. 34.21", 8);
    private final OutilsPage.Champ lonVilleField = new OutilsPage.Champ("ex. -4.01", 8);
    private final JTextArea villeMessage = OutilsPage.message();
    private final JTextArea calculMessage = OutilsPage.message();
    private YearMonth moisAffiche = YearMonth.now();

    public HorairesController() {
        super(12);
        table = new Tableau<>(I18n.t("h.vide"),
                new String[] {I18n.t("horaires.01"), I18n.t("horaires.02"), I18n.t("horaires.03"), I18n.t("horaires.04"),
                        I18n.t("horaires.05"), I18n.t("horaires.06"), I18n.t("horaires.07"), I18n.t("horaires.14")},
                new int[] {110, 65, 65, 65, 65, 65, 65, 80},
                s -> s.getDate().format(FORMAT_DATE), heure(PrayerSchedule::getFajr), heure(PrayerSchedule::getSunrise),
                heure(PrayerSchedule::getDohr), heure(PrayerSchedule::getAsr), heure(PrayerSchedule::getMaghrib),
                heure(PrayerSchedule::getIcha), s -> I18n.t("src." + s.getSource().name()));
        table.quandSelection(this::remplirFormulaire);
        datePicker.setName("datePicker");
        fajrField.setName("fajrField");
        chouroukField.setName("chouroukField");
        dohrField.setName("dohrField");
        asrField.setName("asrField");
        maghribField.setName("maghribField");
        ichaField.setName("ichaField");

        // ----- Calcul automatique selon la ville -----
        construireCalcul();

        // Navigation par mois (EF-A09)
        moisLabel.setFont(com.tawkit.view.Theme.police(Font.BOLD, 16));
        moisLabel.setForeground(com.tawkit.view.Theme.ADMIN_TEXTE);
        moisLabel.setPreferredSize(new java.awt.Dimension(180, 30));
        JButton precedent = OutilsPage.bouton(I18n.droiteAGauche() ? "▶" : "◀", e -> changerMois(-1));
        JButton suivant = OutilsPage.bouton(I18n.droiteAGauche() ? "◀" : "▶", e -> changerMois(1));
        ajouter(OutilsPage.ligne(precedent, moisLabel, suivant));
        ajouter(table, true);

        ajouter(OutilsPage.titre(I18n.t("horaires.08")));
        JPanel grille = new JPanel(new GridLayout(2, 7, 8, 4));
        grille.setOpaque(false);
        for (String cle : new String[] {"horaires.01", "horaires.02", "horaires.03", "horaires.04",
                "horaires.05", "horaires.06", "horaires.07"}) {
            grille.add(OutilsPage.texte(I18n.t(cle)));
        }
        grille.add(datePicker);
        grille.add(fajrField);
        grille.add(chouroukField);
        grille.add(dohrField);
        grille.add(asrField);
        grille.add(maghribField);
        grille.add(ichaField);
        OutilsPage.orienter(grille);
        ajouter(grille);
        JButton enregistrer = OutilsPage.boutonVert(I18n.t("horaires.11"), e -> onEnregistrer());
        enregistrer.setName("btnEnregistrer");
        ajouter(OutilsPage.ligne(OutilsPage.bouton(I18n.t("horaires.10"), e -> onNouveau()), enregistrer,
                OutilsPage.boutonRouge(I18n.t("horaires.12"), e -> onSupprimer())));
        ajouter(messageLabel);
        ajouter(OutilsPage.note(I18n.t("horaires.13")));
        datePicker.setText(LocalDate.now().format(FORMAT_DATE));
        afficherMois();
    }

    private static Function<PrayerSchedule, String> heure(Function<PrayerSchedule, LocalTime> h) {
        return s -> {
            LocalTime t = h.apply(s);
            return t == null ? "—" : t.format(FORMAT_HH_MM);
        };
    }

    private void changerMois(int pas) {
        moisAffiche = moisAffiche.plusMonths(pas);
        afficherMois();
    }

    private void afficherMois() {
        String texte = moisAffiche.format(FORMAT_MOIS.withLocale(I18n.locale()));
        moisLabel.setText(texte.substring(0, 1).toUpperCase() + texte.substring(1));
        table.remplir(prayerDAO.findByMonth(moisAffiche.getYear(), moisAffiche.getMonthValue()));
    }

    private void onNouveau() {
        table.viderSelection();
        datePicker.setText(LocalDate.now().format(FORMAT_DATE));
        for (OutilsPage.Champ champ : champs()) {
            champ.setText("");
        }
        chouroukField.setText("");
        messageLabel.setText("");
    }

    private void onEnregistrer() {
        try {
            PrayerSchedule saisie = lireFormulaire();
            PrayerSchedule existant = prayerDAO.findByDate(saisie.getDate());
            if (existant == null) {
                prayerDAO.save(saisie);
                if (saisie.getId() == 0) {
                    OutilsPage.erreur(messageLabel, I18n.t("h.echec"));
                    return;
                }
                OutilsPage.succes(messageLabel, I18n.t("h.ajoutes"));
            } else {
                saisie.setId(existant.getId());
                // Un horaire calculé puis modifié à la main devient « corrigé » (§ 5.1)
                saisie.setSource(existant.getSource() == PrayerSource.CALCULATED
                        || existant.getSource() == PrayerSource.INTERNET
                        ? PrayerSource.CORRECTED : existant.getSource());
                prayerDAO.update(saisie);
                OutilsPage.succes(messageLabel, I18n.t("h.modifies"));
            }
            moisAffiche = YearMonth.from(saisie.getDate());
            afficherMois();
        } catch (ValidationException e) {
            OutilsPage.erreur(messageLabel, e.getMessage());
        }
    }

    private void onSupprimer() {
        PrayerSchedule choisi = table.selection();
        if (choisi == null) {
            OutilsPage.erreur(messageLabel, I18n.t("h.selection"));
            return;
        }
        if (OutilsPage.confirmer(this, I18n.t("h.confirmerSuppression", choisi.getDate().format(FORMAT_DATE)))) {
            prayerDAO.delete(choisi.getId());
            onNouveau();
            afficherMois();
            OutilsPage.succes(messageLabel, I18n.t("h.supprimes"));
        }
    }

    private PrayerSchedule lireFormulaire() throws ValidationException {
        LocalDate date;
        try {
            date = LocalDate.parse(datePicker.getText().trim(), FORMAT_DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException(I18n.t("h.choisirDate"));
        }
        OutilsPage.Champ[] champs = champs();
        LocalTime[] heures = new LocalTime[5];
        for (int i = 0; i < 5; i++) {
            String texte = champs[i].getText().trim();
            if (!FORMAT_HEURE.matcher(texte).matches()) {
                throw new ValidationException(I18n.t("h.format", I18n.t("priere." + PrayerType.values()[i].name())));
            }
            heures[i] = LocalTime.parse(texte);
        }
        PrayerSchedule s = new PrayerSchedule(date, heures[0], heures[1], heures[2], heures[3], heures[4],
                PrayerSource.MANUAL);
        // Chourouk (lever du soleil) : facultatif
        String chourouk = chouroukField.getText().trim();
        if (!chourouk.isEmpty()) {
            if (!FORMAT_HEURE.matcher(chourouk).matches()) {
                throw new ValidationException(I18n.t("h.formatChourouk"));
            }
            s.setSunrise(LocalTime.parse(chourouk));
        }
        if (!s.validateTimes()) {
            throw new ValidationException(s.getSunrise() == null ? I18n.t("h.ordre") : I18n.t("h.ordreChourouk"));
        }
        return s;
    }

    private void remplirFormulaire(PrayerSchedule s) {
        datePicker.setText(s.getDate().format(FORMAT_DATE));
        fajrField.setText(s.getFajr().format(FORMAT_HH_MM));
        chouroukField.setText(s.getSunrise() == null ? "" : s.getSunrise().format(FORMAT_HH_MM));
        dohrField.setText(s.getDohr().format(FORMAT_HH_MM));
        asrField.setText(s.getAsr().format(FORMAT_HH_MM));
        maghribField.setText(s.getMaghrib().format(FORMAT_HH_MM));
        ichaField.setText(s.getIcha().format(FORMAT_HH_MM));
        messageLabel.setText("");
    }

    private OutilsPage.Champ[] champs() {
        return new OutilsPage.Champ[] {fajrField, dohrField, asrField, maghribField, ichaField};
    }

    // ---------- Calcul automatique ----------

    private void construireCalcul() {
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        autoCheck.setName("autoCheck");
        internetCheck.setName("internetCheck");
        localisationCheck.setName("localisationCheck");
        localisationMessage.setName("localisationMessage");
        calculMessage.setName("calculMessage");
        villeCombo.setName("villeCombo");
        latitudeField.setName("latitudeField");
        longitudeField.setName("longitudeField");
        remplirVilles();
        villeCombo.setMaximumRowCount(16);
        autoCheck.setSelected(o.isCalculAuto());
        internetCheck.setSelected(o.isHorairesInternet());
        localisationCheck.setSelected(o.isLocalisationAuto());
        // Ville : celle choisie, sinon la ville de la mosquée (si elle est dans la liste)
        com.tawkit.model.Mosque mosquee = new MosqueDAO().find();
        Villes.Ville ville = Villes.chercher(!o.getCalculVille().isBlank() ? o.getCalculVille()
                : mosquee == null ? "" : mosquee.getCity());
        if (ville != null) {
            villeCombo.setSelectedItem(ville);
        } else {
            villeCombo.setSelectedIndex(0);   // « Autre lieu (coordonnées) »
        }
        if (!o.getLatitude().isBlank()) {
            latitudeField.setText(o.getLatitude());
            longitudeField.setText(o.getLongitude());
        } else if (ville != null) {
            latitudeField.setText(String.valueOf(ville.latitude()));
            longitudeField.setText(String.valueOf(ville.longitude()));
        }
        villeCombo.addActionListener(e -> {
            if (villeCombo.getSelectedItem() instanceof Villes.Ville v) {
                latitudeField.setText(String.valueOf(v.latitude()));
                longitudeField.setText(String.valueOf(v.longitude()));
            }
        });

        ajouter(OutilsPage.titre(I18n.t("hc.titre")));
        ajouter(autoCheck);
        ajouter(internetCheck);
        // Position : case « automatique » + bouton pour détecter tout de suite
        JButton detecter = OutilsPage.bouton(I18n.t("loc.detecter"), e -> onDetecterPosition());
        detecter.setName("btnDetecterPosition");
        ajouter(localisationCheck);
        ajouter(OutilsPage.ligne(detecter));
        ajouter(localisationMessage);
        ajouter(OutilsPage.ligne(etiquette("hc.ville"), villeCombo));
        ajouter(OutilsPage.ligne(etiquette("hc.latitude"), latitudeField,
                OutilsPage.texte(I18n.t("hc.longitude")), longitudeField));
        JButton calculer = OutilsPage.boutonVert(I18n.t("hc.calculer"), e -> onCalculer());
        calculer.setName("btnCalculer");
        ajouter(OutilsPage.ligne(calculer));
        ajouter(calculMessage);
        ajouter(OutilsPage.separateur());
        construireAjoutVille();
    }

    /**
     * Bouton « Détecter ma position » : Windows est prioritaire, l'IP sert d'estimation,
     * puis l'utilisateur confirme la ville marocaine avant toute modification.
     */
    private void onDetecterPosition() {
        OutilsPage.succes(localisationMessage, I18n.t("loc.enCours"));
        com.tawkit.service.Localisation.detecterEnArrierePlan(r -> {
            if (!r.trouvee()) {
                OutilsPage.erreur(localisationMessage, I18n.t("loc.introuvable"));
                return;
            }
            String ville = r.villeRetenue();
            String question = I18n.t("loc.confirmer", ville);
            if (r.position().estimationIp()) {
                question += "\n" + I18n.t("loc.estimation");
            }
            if (!OutilsPage.confirmer(this, question)) {
                OutilsPage.succes(localisationMessage, I18n.t("loc.annulee", ville));
                return;
            }
            String appliquee = com.tawkit.service.Localisation.appliquer(r.position());
            if (appliquee.isBlank()) {
                OutilsPage.erreur(localisationMessage, I18n.t("loc.introuvable"));
                return;
            }
            String texte = I18n.t("loc.ok", ville,
                    String.format(java.util.Locale.ROOT, "%.4f", r.position().latitude()),
                    String.format(java.util.Locale.ROOT, "%.4f", r.position().longitude()));
            if (r.fuseauDifferent()) {
                texte += "\n" + I18n.t("loc.fuseau", r.position().fuseau());   // l'heure de l'ordinateur ne correspond pas
            }
            OutilsPage.succes(localisationMessage, texte);
            afficherLieuEnregistre();                 // la ville et les coordonnées affichées suivent
            moisAffiche = YearMonth.now();
            afficherMois();
            Navigation.rafraichirDisplay();
        });
    }

    /** Affiche dans la page la ville (ou les coordonnées) enregistrée comme lieu de calcul. */
    private void afficherLieuEnregistre() {
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        Villes.Ville ville = Villes.chercher(o.getCalculVille());
        if (ville != null) {
            villeCombo.setSelectedItem(ville);
            latitudeField.setText(String.valueOf(ville.latitude()));
            longitudeField.setText(String.valueOf(ville.longitude()));
        } else {
            villeCombo.setSelectedIndex(0);           // « Autre lieu (coordonnées) »
            latitudeField.setText(o.getLatitude());
            longitudeField.setText(o.getLongitude());
        }
    }

    /** Liste des villes : « Autre lieu », les villes du Maroc, puis celles ajoutées. */
    private void remplirVilles() {
        villeCombo.removeAllItems();
        villeCombo.addItem(I18n.t("hc.autre"));
        for (Villes.Ville v : Villes.toutes()) {
            villeCombo.addItem(v);
        }
    }

    // ---------- Ajouter une ville ----------

    private void construireAjoutVille() {
        nomVilleField.setName("nomVilleField");
        nomArabeField.setName("nomArabeField");
        latVilleField.setName("latVilleField");
        lonVilleField.setName("lonVilleField");
        villeMessage.setName("villeMessage");

        ajouter(OutilsPage.titre(I18n.t("hv.titre")));
        ajouter(OutilsPage.ligne(etiquette("hv.nom"), nomVilleField));
        ajouter(OutilsPage.ligne(etiquette("hv.nomAr"), nomArabeField));
        ajouter(OutilsPage.ligne(etiquette("hc.latitude"), latVilleField,
                OutilsPage.texte(I18n.t("hc.longitude")), lonVilleField));
        JButton ajouterVille = OutilsPage.boutonVert(I18n.t("hv.ajouter"), e -> onAjouterVille());
        ajouterVille.setName("btnAjouterVille");
        JButton supprimerVille = OutilsPage.bouton(I18n.t("hv.supprimer"), e -> onSupprimerVille());
        supprimerVille.setName("btnSupprimerVille");
        ajouter(OutilsPage.ligne(ajouterVille, supprimerVille));
        ajouter(villeMessage);
        ajouter(OutilsPage.separateur());
    }

    private void onAjouterVille() {
        String nom = nomVilleField.getText().trim();
        if (nom.length() < 2) {
            OutilsPage.erreur(villeMessage, I18n.t("hv.nomVide"));
            return;
        }
        if (Villes.chercher(nom) != null) {
            OutilsPage.erreur(villeMessage, I18n.t("hv.existe", nom));
            return;
        }
        double lat;
        double lon;
        try {
            lat = Double.parseDouble(latVilleField.getText().trim().replace(',', '.'));
            lon = Double.parseDouble(lonVilleField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            OutilsPage.erreur(villeMessage, I18n.t("hv.coordonnees"));
            return;
        }
        if (!Villes.auMaroc(lat, lon)) {
            OutilsPage.erreur(villeMessage, I18n.t("hv.coordonnees"));
            return;
        }
        if (!new com.tawkit.dao.VilleDAO().ajouter(nom, nomArabeField.getText(), lat, lon)) {
            OutilsPage.erreur(villeMessage, I18n.t("hv.echec"));
            return;
        }
        remplirVilles();
        villeCombo.setSelectedItem(Villes.chercher(nom));   // choisie pour le calcul : il reste à cliquer « Enregistrer et calculer »
        nomVilleField.setText("");
        nomArabeField.setText("");
        latVilleField.setText("");
        lonVilleField.setText("");
        OutilsPage.succes(villeMessage, I18n.t("hv.ok", nom));
    }

    private void onSupprimerVille() {
        Object choix = villeCombo.getSelectedItem();
        if (!(choix instanceof Villes.Ville v) || !v.ajoutee()) {
            OutilsPage.erreur(villeMessage, I18n.t("hv.pasAjoutee"));
            return;
        }
        if (!OutilsPage.confirmer(this, I18n.t("hv.confirmer", v.nom()))) {
            return;
        }
        new com.tawkit.dao.VilleDAO().supprimer(v.nom());
        remplirVilles();
        villeCombo.setSelectedIndex(0);
        OutilsPage.succes(villeMessage, I18n.t("hv.supprimee", v.nom()));
    }

    private void onCalculer() {
        OptionsTawkit o = OptionsTawkit.depuis(optionsDAO.lireTout());
        o.setCalculAuto(autoCheck.isSelected());
        o.setHorairesInternet(internetCheck.isSelected());
        o.setLocalisationAuto(localisationCheck.isSelected());
        Object choix = villeCombo.getSelectedItem();
        if (choix instanceof Villes.Ville v) {
            o.setCalculVille(v.nom());
            o.setLatitude("");
            o.setLongitude("");
            latitudeField.setText(String.valueOf(v.latitude()));
            longitudeField.setText(String.valueOf(v.longitude()));
        } else {
            try {
                double lat = Double.parseDouble(latitudeField.getText().trim().replace(',', '.'));
                double lon = Double.parseDouble(longitudeField.getText().trim().replace(',', '.'));
                if (!Villes.auMaroc(lat, lon)) {
                    OutilsPage.erreur(calculMessage, I18n.t("hv.coordonnees"));
                    return;
                }
                o.setCalculVille("");
                o.setLatitude(String.valueOf(lat));
                o.setLongitude(String.valueOf(lon));
            } catch (NumberFormatException e) {
                OutilsPage.erreur(calculMessage, I18n.t("hv.coordonnees"));
                return;
            }
        }
        if (!o.isCalculAuto()) {
            optionsDAO.enregistrer(o.versMap());
            OutilsPage.succes(calculMessage, I18n.t("hc.desactive"));
            return;
        }
        if (HorairesAutomatiques.lieu(o, null) == null) {
            OutilsPage.erreur(calculMessage, I18n.t("hc.lieuInconnu"));
            return;
        }
        optionsDAO.enregistrer(o.versMap());
        int jours = HorairesAutomatiques.recalculer(62);
        moisAffiche = YearMonth.now();
        afficherMois();
        OutilsPage.succes(calculMessage, I18n.t("hc.ok", jours));
        if (o.isHorairesInternet()) {
            // Ensuite, en arrière-plan : les horaires de l'API remplacent le calcul si Internet marche
            OutilsPage.succes(calculMessage, I18n.t("hc.ok", jours) + "\n" + I18n.t("hc.internetEnCours"));
            HorairesInternet.actualiserEnArrierePlan(62, n -> {
                afficherMois();
                Navigation.rafraichirDisplay();
                if (n >= 0) {
                    OutilsPage.succes(calculMessage, I18n.t("hc.internetOk"));
                } else {
                    OutilsPage.succes(calculMessage, I18n.t("hc.ok", jours) + "\n" + I18n.t("hc.internetKo"));
                }
            });
        }
    }

    private static JLabel etiquette(String cle) {
        JLabel l = OutilsPage.texte(I18n.t(cle));
        l.setPreferredSize(new java.awt.Dimension(120, l.getPreferredSize().height));
        return l;
    }
}
