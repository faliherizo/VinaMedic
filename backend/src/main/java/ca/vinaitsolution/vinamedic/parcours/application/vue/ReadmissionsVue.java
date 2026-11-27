package ca.vinaitsolution.vinamedic.parcours.application.vue;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;

import java.math.BigDecimal;
import java.util.Optional;

/** Taux de réadmission d'une installation (ST-18) : comptes, taux (absent sans séjour index), délai appliqué et page du détail. */
public record ReadmissionsVue(long sejoursIndex, long readmissions, Optional<BigDecimal> taux, int delaiJours, Page<ReadmissionVue> detail) {
}
