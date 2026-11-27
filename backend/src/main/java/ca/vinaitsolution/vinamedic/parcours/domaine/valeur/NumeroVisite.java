package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Numéro de visite attribué par le système source (HL7 PV1-19), unique dans l'installation. */
public record NumeroVisite(String valeur) {

    static final String INVALIDE = "parcours.sejour.numero-invalide";
    private static final Pattern FORMAT = Pattern.compile("[!-~]{1,30}");

    public NumeroVisite {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("numeroVisite", INVALIDE);
        }
    }
}
