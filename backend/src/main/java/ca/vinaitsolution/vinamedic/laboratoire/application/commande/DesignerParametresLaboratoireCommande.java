package ca.vinaitsolution.vinamedic.laboratoire.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Catalogues désignés (vide : désignation retirée) et codes d'observation d'organisme du tenant. */
public record DesignerParametresLaboratoireCommande(LocataireId locataire, Optional<UUID> catalogueSpecimens,
                                                   Optional<UUID> catalogueOrganismes, List<String> codesObservation) {

    public DesignerParametresLaboratoireCommande {
        codesObservation = List.copyOf(codesObservation);
    }
}
