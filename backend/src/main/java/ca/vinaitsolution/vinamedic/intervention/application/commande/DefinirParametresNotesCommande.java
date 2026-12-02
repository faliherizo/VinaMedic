package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;

/** Désigne le type d'identifiant imprimé comme NAM sur les notes (UUID textuel ; vide : aucun). */
public record DefinirParametresNotesCommande(LocataireId locataire, Optional<String> typeAssuranceMaladie) {

    public DefinirParametresNotesCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(typeAssuranceMaladie, "typeAssuranceMaladie");
    }
}
