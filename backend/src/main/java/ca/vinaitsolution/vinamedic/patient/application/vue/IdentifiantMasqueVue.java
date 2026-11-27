package ca.vinaitsolution.vinamedic.patient.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Identifiant affichable : seulement le masque ; le libellé du type est résolu par le client via le référentiel. */
public record IdentifiantMasqueVue(UUID id, UUID typeIdentifiantId, Optional<UUID> installationId,
                                   String valeurMasquee) {
}
