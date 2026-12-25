package com.tawkit.util;

import java.util.Map;

/**
 * Affiche un message dans UNE seule langue : celle choisie pour l'écran.
 *
 * Les messages fournis par défaut sont écrits « texte arabe — traduction française ».
 * En arabe, on garde la partie arabe ; en français, la traduction ; en anglais,
 * la traduction anglaise quand elle est connue (messages par défaut), sinon la française.
 * Un message écrit par l'administrateur dans une seule langue est affiché tel quel.
 */
public final class TexteBilingue {

    /** Annonce d'accueil créée avec la base : traduite selon la langue de l'écran. */
    public static final String ACCUEIL_PAR_DEFAUT = "Bienvenue à la mosquée";

    /** Traductions anglaises des invocations et adhkar fournis par défaut (clé = partie arabe). */
    private static final Map<String, String> ANGLAIS = Map.of(
            "اللهم افتح لي أبواب رحمتك",
            "O Allah, open for me the gates of Your mercy.",
            "اللهم رب هذه الدعوة التامة والصلاة القائمة، آت محمداً الوسيلة والفضيلة وابعثه مقاماً محموداً الذي وعدته",
            "O Allah, Lord of this perfect call and of the prayer about to be performed, grant Muhammad the intercession and excellence.",
            "اللهم إني أسألك العفو والعافية في الدنيا والآخرة",
            "O Allah, I ask You for pardon and well-being in this world and in the Hereafter.",
            "سبحان الله وبحمده، سبحان الله العظيم",
            "Glory and praise be to Allah, glory be to Allah the Almighty.",
            "أستغفر الله، أستغفر الله، أستغفر الله",
            "I seek forgiveness from Allah (3 times).",
            "اللهم أنت السلام ومنك السلام، تباركت ذا الجلال والإكرام",
            "O Allah, You are Peace and from You comes peace; blessed are You, O Owner of Majesty and Honour.",
            "سبحان الله (33)، الحمد لله (33)، الله أكبر (33)، لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير",
            "Glory be to Allah (33), praise be to Allah (33), Allah is the Greatest (33), then: there is no god but Allah alone, "
                    + "without partner; His is the dominion and the praise, and He has power over all things.",
            "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير، اللهم لا مانع لما أعطيت، ولا معطي لما منعت، ولا ينفع ذا الجد منك الجد",
            "O Allah, none can withhold what You give, nor give what You withhold, "
                    + "and the wealth of the wealthy is of no avail before You.");

    /** Noms arabes des sources des messages par défaut. */
    private static final Map<String, String> SOURCES_AR = Map.of(
            "Sahih Muslim", "صحيح مسلم",
            "Sahih al-Bukhari", "صحيح البخاري",
            "Sahih al-Bukhari & Muslim", "صحيح البخاري ومسلم",
            "Sunan Ibn Majah", "سنن ابن ماجه",
            "Sunan at-Tirmidhi", "سنن الترمذي",
            "Sunan Abi Dawud", "سنن أبي داود");

    private TexteBilingue() {
    }

    /** Le texte du message dans la langue actuelle de l'écran. */
    public static String pourLangue(String texte) {
        if (texte == null) {
            return "";
        }
        String t = texte.trim();
        if (t.equals(ACCUEIL_PAR_DEFAUT)) {
            return I18n.t("d.accueil");
        }
        int sep = t.indexOf(" — ");
        String separateur = " — ";
        if (sep < 0) {
            sep = t.indexOf('\n');
            separateur = "\n";
        }
        if (sep <= 0) {
            return t;   // une seule langue : affiché tel quel
        }
        String a = t.substring(0, sep).trim();
        String b = t.substring(sep + separateur.length()).trim();
        String arabe = estArabe(a) ? a : estArabe(b) ? b : null;
        if (arabe == null) {
            return t;   // deux parties non arabes : rien à choisir
        }
        String autre = arabe == a ? b : a;
        if (I18n.droiteAGauche()) {
            return arabe;
        }
        if ("en".equals(I18n.langue())) {
            String en = ANGLAIS.get(arabe);
            if (en != null) {
                return en;
            }
        }
        return autre;
    }

    /** La source dans la langue actuelle (nom arabe pour les sources connues). */
    public static String source(String source) {
        if (source == null) {
            return "";
        }
        String s = source.trim();
        if (I18n.droiteAGauche()) {
            return SOURCES_AR.getOrDefault(s, s);
        }
        return s;
    }

    /** Vrai si le texte contient plus de lettres arabes que de lettres latines. */
    public static boolean estArabe(String s) {
        int arabes = 0;
        int autres = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF || c >= 0xFB50 && c <= 0xFEFF) {
                arabes++;
            } else if (Character.isLetter(c)) {
                autres++;
            }
        }
        return arabes > autres;
    }
}
