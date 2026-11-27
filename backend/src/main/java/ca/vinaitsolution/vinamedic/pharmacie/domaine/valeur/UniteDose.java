package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Unité de la DDD telle que l'OMS la publie (ex. {@code g}, {@code mg}, {@code MU}) : 1 à 10 caractères. */
public record UniteDose(String code) {

    static final String INVALIDE = "pharmacie.ddd.unite-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Za-zµ][A-Za-z0-9µ./]{0,9}");

    public UniteDose {
        if (code == null || !FORMAT.matcher(code).matches()) {
            throw ValidationEchouee.surLeChamp("unite", INVALIDE);
        }
    }
}
