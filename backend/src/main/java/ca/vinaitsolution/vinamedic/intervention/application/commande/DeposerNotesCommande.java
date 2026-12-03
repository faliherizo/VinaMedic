package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Envoie les dépôts HL7 en attente du tenant (VM-13c), par lot. */
public record DeposerNotesCommande(LocataireId locataire) {

    public DeposerNotesCommande {
        Objects.requireNonNull(locataire, "locataire");
    }
}
