package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.Optional;

/** Transfert (unité présente) ou sortie (sans unité) d'un séjour désigné par son installation et son numéro de visite. */
public record PassageVue(String installationId, String numeroVisite, Optional<String> uniteId, LocalDateTime moment) {
}
