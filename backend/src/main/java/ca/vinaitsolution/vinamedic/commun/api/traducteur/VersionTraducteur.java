package ca.vinaitsolution.vinamedic.commun.api.traducteur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.VersionRequise;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Version d'un agrégat ⇄ étiquette d'entité HTTP (RFC 9110 §8.8.3) : {@code ETag} à la lecture, {@code If-Match} exigé à la
 * modification (ADR 0040). Seule l'étiquette forte d'une version précise est admise : ni {@code *}, ni {@code W/}, ni liste.
 */
public final class VersionTraducteur {

    public static final String SI_CORRESPOND = "If-Match";
    static final String FORMAT_INVALIDE = "commun.validation.format-invalide";
    private static final Pattern ETIQUETTE = Pattern.compile("^\"(\\d{1,18})\"$");

    private VersionTraducteur() {
    }

    public static String etiquette(VersionAgregat version) {
        return "\"" + version.numero() + "\"";
    }

    /**
     * @throws VersionRequise    si l'en-tête est absent ou vide (428)
     * @throws ValidationEchouee si l'en-tête n'est pas l'étiquette forte d'une version (400)
     */
    public static VersionAgregat versionLue(Optional<String> siCorrespond) {
        String valeur = siCorrespond.map(String::strip).filter(texte -> !texte.isEmpty()).orElseThrow(VersionRequise::new);
        Matcher lue = ETIQUETTE.matcher(valeur);
        if (!lue.matches()) {
            throw ValidationEchouee.surLeChamp(SI_CORRESPOND, FORMAT_INVALIDE);
        }
        return new VersionAgregat(Long.parseLong(lue.group(1)));
    }
}
