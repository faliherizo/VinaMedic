package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Code d'une valeur de catalogue du tenant (type ou résultat d'intervention, ADR 0005), au motif des codes du référentiel.
 * L'appartenance au catalogue désigné se vérifie à part, au référentiel.
 */
public record CodeValeur(String code) {

    public static final String TYPE = "type";
    public static final String RESULTAT = "resultat";
    public static final String TYPE_INCONNU = "intervention.type.inconnu";
    public static final String RESULTAT_INCONNU = "intervention.resultat.inconnu";
    /** Forme d'un code de catalogue, reprise par les filtres des interventions (VM-26). */
    static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");

    public CodeValeur {
        if (code == null || !FORMAT.matcher(code).matches()) {
            throw new IllegalArgumentException("Code de valeur mal formé");
        }
    }

    /** Type saisi : un code mal formé ne peut désigner aucune valeur du catalogue (400 sur {@code type}). */
    public static CodeValeur type(String saisi) {
        return saisi(saisi, TYPE, TYPE_INCONNU);
    }

    /** Résultat saisi : un code mal formé ne peut désigner aucune valeur du catalogue (400 sur {@code resultat}). */
    public static CodeValeur resultat(String saisi) {
        return saisi(saisi, RESULTAT, RESULTAT_INCONNU);
    }

    private static CodeValeur saisi(String saisi, String champ, String erreur) {
        if (saisi == null || !FORMAT.matcher(saisi).matches()) {
            throw ValidationEchouee.surLeChamp(champ, erreur);
        }
        return new CodeValeur(saisi);
    }
}
