package com.tawkit.service;

import com.tawkit.dao.AdminDAO;
import com.tawkit.dao.OptionsDAO;
import com.tawkit.exception.AuthenticationException;
import com.tawkit.exception.ValidationException;
import com.tawkit.model.Admin;
import com.tawkit.util.I18n;
import com.tawkit.util.PasswordHasher;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

/**
 * Mot de passe oublié : l'administrateur répond à sa question secrète pour choisir un
 * nouveau mot de passe. La réponse est chiffrée comme un mot de passe (PBKDF2 + sel) ;
 * majuscules, accents, espaces et tirets ne comptent pas. Après 5 erreurs : 15 minutes d'attente.
 */
public class RecuperationService {

    static final String CLE_QUESTION = "recuperation.question";
    static final String CLE_REPONSE = "recuperation.reponse";
    static final String CLE_SEL = "recuperation.sel";
    private static final int ESSAIS_MAX = 5;
    private static final Duration BLOCAGE = Duration.ofMinutes(15);

    private static int erreurs = 0;
    private static Instant bloqueJusqua = Instant.EPOCH;

    private final OptionsDAO optionsDAO;
    private final AdminDAO adminDAO;

    /** Service qui travaille sur la vraie base (app_option et admin). */
    public RecuperationService() {
        this(new OptionsDAO(), new AdminDAO());
    }

    /** Service avec des DAO donnés (utilisé dans les tests). */
    public RecuperationService(OptionsDAO optionsDAO, AdminDAO adminDAO) {
        this.optionsDAO = optionsDAO;
        this.adminDAO = adminDAO;
    }

    /** Question enregistrée, ou "" s'il n'y en a pas. */
    public String question() {
        Map<String, String> o = optionsDAO.lireTout();
        String q = o.getOrDefault(CLE_QUESTION, "");
        return o.getOrDefault(CLE_REPONSE, "").isBlank() ? "" : q;
    }

    /** Vrai si une question et le hash d'une réponse sont enregistrés. */
    public boolean estConfiguree() {
        return !question().isBlank();
    }

    /** Enregistre (ou remplace) la question et la réponse. */
    public void definir(String question, char[] reponse) throws ValidationException {
        String q = question == null ? "" : question.trim();
        if (q.isEmpty()) {
            throw new ValidationException(I18n.t("rc.questionVide"));
        }
        char[] propre = normaliser(reponse);
        try {
            if (propre.length < 2) {
                throw new ValidationException(I18n.t("rc.reponseCourte"));
            }
            String sel = PasswordHasher.generateSalt();
            optionsDAO.enregistrer(Map.of(CLE_QUESTION, q, CLE_SEL, sel, CLE_REPONSE, PasswordHasher.hash(propre, sel)));
        } finally {
            Arrays.fill(propre, ' ');
        }
    }

    /**
     * Vérifie l'identifiant et la réponse, puis remplace le mot de passe.
     *
     * @throws AuthenticationException identifiant ou réponse faux, ou trop d'essais
     * @throws ValidationException     nouveau mot de passe trop court ou différent de la confirmation
     */
    public void reinitialiser(String identifiant, char[] reponse, char[] nouveau, char[] confirmation)
            throws AuthenticationException, ValidationException {
        long minutes = minutesDeBlocage();
        if (minutes > 0) {
            throw new AuthenticationException(I18n.t("rc.bloque", minutes));
        }
        if (nouveau.length < 8) {
            throw new ValidationException(I18n.t("p.mdpCourt"));
        }
        if (!Arrays.equals(nouveau, confirmation)) {
            throw new ValidationException(I18n.t("p.mdpDifferents"));
        }
        Map<String, String> o = optionsDAO.lireTout();
        String sel = o.getOrDefault(CLE_SEL, "");
        String attendu = o.getOrDefault(CLE_REPONSE, "");
        Admin admin = identifiant == null ? null : adminDAO.findByUsername(identifiant.trim());
        char[] propre = normaliser(reponse);
        boolean bon;
        try {
            bon = admin != null && !attendu.isBlank() && PasswordHasher.verify(propre, sel, attendu);
        } finally {
            Arrays.fill(propre, ' ');
        }
        if (!bon) {
            synchronized (RecuperationService.class) {
                erreurs++;
                if (erreurs >= ESSAIS_MAX) {
                    erreurs = 0;
                    bloqueJusqua = Instant.now().plus(BLOCAGE);
                }
            }
            throw new AuthenticationException(I18n.t("rc.incorrect"));
        }
        synchronized (RecuperationService.class) {
            erreurs = 0;
        }
        String nouveauSel = PasswordHasher.generateSalt();
        admin.changePassword(PasswordHasher.hash(nouveau, nouveauSel), nouveauSel);
        adminDAO.updatePassword(admin);
    }

    /** Minutes d'attente restantes après 5 erreurs (0 si on peut essayer). */
    public static long minutesDeBlocage() {
        long secondes = Duration.between(Instant.now(), bloqueJusqua).getSeconds();
        return secondes <= 0 ? 0 : (secondes + 59) / 60;
    }

    /** « Al-Hoceïma » = « al hoceima » = « ALHOCEIMA » : seuls les lettres et chiffres comptent. */
    static char[] normaliser(char[] reponse) {
        String s = Normalizer.normalize(new String(reponse == null ? new char[0] : reponse), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
        return s.toCharArray();
    }
}
