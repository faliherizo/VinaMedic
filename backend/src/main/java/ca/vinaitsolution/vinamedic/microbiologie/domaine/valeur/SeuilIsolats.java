package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

/**
 * Nombre minimal de premiers isolats testés en dessous duquel une case de l'antibiogramme cumulé est masquée (CLSI M39 : 30 par
 * défaut, R-8 de VM-14) ; paramètre du tenant, de 1 à {@value #MAXIMUM}.
 */
public record SeuilIsolats(int valeur) {

    public static final String INVALIDE = "microbiologie.cumul.seuil-invalide";
    public static final int MAXIMUM = 1_000;
    public static final SeuilIsolats DEFAUT = new SeuilIsolats(30);

    public SeuilIsolats {
        if (valeur < 1 || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("seuilMinimal", INVALIDE);
        }
    }

    /** Vrai si ce nombre d'isolats testés n'atteint pas le seuil : le % S ne se publie pas. */
    public boolean masque(int testes) {
        return testes < valeur;
    }
}
