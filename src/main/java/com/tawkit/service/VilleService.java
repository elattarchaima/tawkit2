package com.tawkit.service;

import com.tawkit.dao.MosqueDAO;
import com.tawkit.dao.OptionsDAO;
import com.tawkit.model.Mosque;
import com.tawkit.model.OptionsTawkit;
import com.tawkit.util.Villes;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import javax.swing.SwingUtilities;

/** Source commune de vérité pour la ville et ses coordonnées. */
public final class VilleService {

    public static final String PROPRIETE_VILLE = "ville";
    public static final String PROPRIETE_VILLES = "villes";

    private static final PropertyChangeSupport EVENEMENTS = new PropertyChangeSupport(VilleService.class);
    private static int derniersJoursRecalculés;

    private VilleService() {
    }

    public static void ajouterEcouteur(PropertyChangeListener listener) {
        EVENEMENTS.addPropertyChangeListener(listener);
    }

    public static void retirerEcouteur(PropertyChangeListener listener) {
        EVENEMENTS.removePropertyChangeListener(listener);
    }

    /** Résout une ville connue ou ajoutée, puis synchronise la mosquée et les options de calcul. */
    public static Villes.Ville changerVille(String nom, boolean recalculer) {
        Villes.Ville ville = Villes.chercher(nom);
        if (ville == null) {
            return null;
        }

        Mosque mosque = new MosqueDAO().find();
        if (mosque == null) {
            return null;
        }
        String ancienneVille = mosque.getCity();
        boolean dejaSynchrone = ville.nom().equalsIgnoreCase(ancienneVille);
        mosque.setCity(ville.nom());
        mosque.setLatitude(ville.latitude());
        mosque.setLongitude(ville.longitude());
        new MosqueDAO().update(mosque);

        OptionsDAO optionsDAO = new OptionsDAO();
        OptionsTawkit options = OptionsTawkit.depuis(optionsDAO.lireTout());
        options.setCalculVille(ville.nom());
        options.setLatitude("");
        options.setLongitude("");
        optionsDAO.enregistrer(options.versMap());

        if (recalculer) {
            derniersJoursRecalculés = HorairesAutomatiques.recalculer(62);
        }

        if (!dejaSynchrone) {
            notifier(PROPRIETE_VILLE, ancienneVille, ville.nom());
        }
        return ville;
    }

    public static String villeActuelle() {
        OptionsTawkit options = OptionsTawkit.depuis(new OptionsDAO().lireTout());
        if (!options.getCalculVille().isBlank()) {
            return options.getCalculVille();
        }
        Mosque mosque = new MosqueDAO().find();
        return mosque == null ? "" : mosque.getCity();
    }

    /** Notifie les listes après ajout ou suppression d'une ville personnalisée. */
    public static void notifierListesVilles() {
        Villes.oublier();
        notifier(PROPRIETE_VILLES, null, Villes.toutes());
    }

    public static int derniersJoursRecalculés() {
        return derniersJoursRecalculés;
    }

    private static void notifier(String propriete, Object ancien, Object nouveau) {
        Runnable notification = () -> EVENEMENTS.firePropertyChange(propriete, ancien, nouveau);
        if (SwingUtilities.isEventDispatchThread()) {
            notification.run();
        } else {
            SwingUtilities.invokeLater(notification);
        }
    }
}
