package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;

import java.util.Objects;

/** Valeurs des filtres d'une liste visible de l'utilisateur (VM-26). */
public record LireValeursFiltresListeRequete(LocataireId locataire, ListeTravailId liste) {

    public LireValeursFiltresListeRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(liste, "liste");
    }
}
