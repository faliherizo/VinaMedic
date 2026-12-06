package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.util.Optional;

/** Ligne ventilée : valeurs des axes demandés (les autres vides, médecin compris), jours-présence de sa population, indicateurs. */
public record LigneConsommationVue(Optional<LieuConsommationVue> installation, Optional<LieuConsommationVue> unite,
                                   Optional<MoleculeConsommationVue> molecule, Optional<String> classeAtc, Optional<String> voie,
                                   long joursPresence, IndicateursConsommationVue indicateurs,
                                   Optional<MedecinConsommationVue> medecin) {
}
