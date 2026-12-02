package ca.vinaitsolution.vinamedic.rapport.infrastructure.source;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;

/** Cellules d'un tableau de rapport : libellé dans la langue (sinon français, sinon code) et nombres en notation neutre. */
public final class Cellules {

    private Cellules() {
    }

    public static String libelle(Map<String, String> libelles, String langue, String code) {
        return libelles.getOrDefault(langue, libelles.getOrDefault("fr-CA", code));
    }

    public static String nombre(long valeur) {
        return Long.toString(valeur);
    }

    /** Deux décimales, arrondi au plus proche ; vide si non calculable (ex. aucun jour-présence). */
    public static String decimal(Optional<BigDecimal> valeur) {
        return valeur.map(Cellules::decimal).orElse("");
    }

    public static String decimal(BigDecimal valeur) {
        return valeur.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
