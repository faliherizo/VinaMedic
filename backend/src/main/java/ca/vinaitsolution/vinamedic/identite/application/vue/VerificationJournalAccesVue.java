package ca.vinaitsolution.vinamedic.identite.application.vue;

import java.util.Optional;

/** Résultat de la vérification du journal des accès (EF-34, VM-21) : maillons vérifiés, premier rang altéré s'il y en a un. */
public record VerificationJournalAccesVue(boolean estIntegre, long maillons, Optional<Long> premierRangAltere) {
}
