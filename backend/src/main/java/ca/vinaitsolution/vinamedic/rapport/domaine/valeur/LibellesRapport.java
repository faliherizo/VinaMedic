package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Map;

/** Libellés d'un modèle de rapport : le français est exigé, chaque libellé non vide et borné. */
public record LibellesRapport(Map<String, String> parLangue) {

    public static final String INVALIDES = "rapport.modele.libelles-invalides";

    public LibellesRapport {
        if (parLangue == null || estInvalide(parLangue.get("fr-CA")) || parLangue.values().stream().anyMatch(LibellesRapport::estInvalide)) {
            throw ValidationEchouee.surLeChamp("libelles", INVALIDES);
        }
        parLangue = Map.copyOf(parLangue);
    }

    private static boolean estInvalide(String libelle) {
        return libelle == null || libelle.isBlank() || libelle.length() > 120;
    }
}
