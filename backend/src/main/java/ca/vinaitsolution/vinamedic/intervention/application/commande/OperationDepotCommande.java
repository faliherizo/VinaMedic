package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;

import java.util.Objects;

/** Geste sur un dépôt du tenant (VM-13c) : rejeu, récupération du document ou accusé, par la personne ou le système qui agit. */
public record OperationDepotCommande(LocataireId locataire, DepotId depot, Acteur acteur) {

    public OperationDepotCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(depot, "depot");
        Objects.requireNonNull(acteur, "acteur");
    }
}
