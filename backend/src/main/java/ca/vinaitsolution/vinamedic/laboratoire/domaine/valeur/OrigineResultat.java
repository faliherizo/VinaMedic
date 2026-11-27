package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Identité d'un résultat chez sa source : système source (clé des correspondances) et identifiant du résultat (OBR-3.1). */
public record OrigineResultat(String systemeSource, String identifiant) {

    public static final int LONGUEUR_IDENTIFIANT = 50;
    static final String INVALIDE = "laboratoire.resultat.origine-invalide";
    private static final Pattern SYSTEME = Pattern.compile("[A-Z0-9][A-Z0-9_-]{0,29}");

    public OrigineResultat {
        if (systemeSource == null || !SYSTEME.matcher(systemeSource).matches()) {
            throw ValidationEchouee.surLeChamp("systemeSource", INVALIDE);
        }
        if (identifiant == null || identifiant.isBlank() || identifiant.length() > LONGUEUR_IDENTIFIANT) {
            throw ValidationEchouee.surLeChamp("identifiantSource", INVALIDE);
        }
    }
}
