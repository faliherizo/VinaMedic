package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Numéro de l'isolat dans la culture, tel que transmis en OBX-4 (sous-identifiant) ; {@code 1} quand la source n'en donne pas. */
public record NumeroIsolat(String valeur) {

    public static final String ILLISIBLE = "microbiologie.isolat.numero-illisible";
    public static final String PAR_DEFAUT = "1";
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9._-]{1,20}");

    public NumeroIsolat {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("numeroIsolat", ILLISIBLE);
        }
    }
}
