package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;

/** Annulation transmise par un autre module : séjour (installation, visite), nature visée (ADMISSION — le séjour entier, VM-20 —, TRANSFERT ou SORTIE), moment. */
public record AnnulationVue(String installationId, String numeroVisite, String nature, LocalDateTime moment) {
}
