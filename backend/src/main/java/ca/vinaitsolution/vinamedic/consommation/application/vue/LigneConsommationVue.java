package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.util.Optional;

/** Ligne ventilée : valeurs des axes demandés (les autres vides), jours-présence de sa population et indicateurs. */
public record LigneConsommationVue(Optional<LieuConsommationVue> installation, Optional<LieuConsommationVue> unite,
                                   Optional<MoleculeConsommationVue> molecule, Optional<String> classeAtc, Optional<String> voie,
                                   long joursPresence, IndicateursConsommationVue indicateurs) {
}
