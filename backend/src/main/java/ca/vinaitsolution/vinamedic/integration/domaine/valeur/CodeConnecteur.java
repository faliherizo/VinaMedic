package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code d'un connecteur du tenant (ex. {@code CLINIBASE-HULL}), unique dans le tenant ; il figure dans l'URL de réception. */
public record CodeConnecteur(String valeur) {

    static final String INVALIDE = "integration.connecteur.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_-]{0,29}");

    public CodeConnecteur {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }
}
