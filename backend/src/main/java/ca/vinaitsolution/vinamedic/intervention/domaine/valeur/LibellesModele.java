package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Map;

/** Libellés d'un modèle par langue : le français canadien est exigé, chaque libellé est non vide et borné. */
public record LibellesModele(Map<String, String> parLangue) {

    public static final String REFERENCE = "fr-CA";
    public static final int LONGUEUR_MAXIMALE = 120;
    public static final String INVALIDES = "intervention.modele.libelles-invalides";

    public LibellesModele {
        if (parLangue == null || estInvalide(parLangue.get(REFERENCE))
                || parLangue.values().stream().anyMatch(LibellesModele::estInvalide)) {
            throw ValidationEchouee.surLeChamp("libelles", INVALIDES);
        }
        parLangue = Map.copyOf(parLangue);
    }

    private static boolean estInvalide(String libelle) {
        return libelle == null || libelle.isBlank() || libelle.length() > LONGUEUR_MAXIMALE;
    }
}
