package ca.vinaitsolution.vinamedic.intervention.application.vue;

import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Paramètres des notes du tenant : type d'identifiant imprimé comme NAM ; stratégie de dépôt et destination du moteur (VM-13c). */
public record ParametresNotesVue(Optional<UUID> typeAssuranceMaladie, String strategieDepot, Optional<DestinationMllp> destinationDepot) {

    public ParametresNotesVue {
        Objects.requireNonNull(typeAssuranceMaladie, "typeAssuranceMaladie");
        Objects.requireNonNull(strategieDepot, "strategieDepot");
        Objects.requireNonNull(destinationDepot, "destinationDepot");
    }
}
