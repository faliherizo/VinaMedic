package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;

/** Nom d'une liste de travail : 1 à {@value #LONGUEUR_MAXIMALE} caractères, espaces de bord retirés ; unique dans le tenant. */
public record NomListe(String valeur) {

    public static final int LONGUEUR_MAXIMALE = 120;
    public static final String INVALIDE = "suivi.liste-travail.nom-invalide";

    public NomListe {
        Objects.requireNonNull(valeur, "valeur");
        valeur = valeur.strip();
        if (valeur.isEmpty() || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("nom", INVALIDE);
        }
    }
}
