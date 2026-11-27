package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Unité de la DDD : code d'une valeur du catalogue que le tenant a désigné pour les unités (ex. {@code G}, {@code MG}, {@code MU}) ;
 * le libellé affiché (« g ») est celui de la valeur du catalogue.
 */
public record UniteDose(String code) {

    static final String INVALIDE = "pharmacie.ddd.unite-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");

    public UniteDose {
        if (code == null || !FORMAT.matcher(code).matches()) {
            throw ValidationEchouee.surLeChamp("unite", INVALIDE);
        }
    }
}
