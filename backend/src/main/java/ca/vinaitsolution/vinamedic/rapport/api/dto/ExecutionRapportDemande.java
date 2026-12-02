package ca.vinaitsolution.vinamedic.rapport.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Rapport ad hoc : type, filtres à valeurs multiples, regroupement, période fixe (du, au) ou glissante (jours). */
public record ExecutionRapportDemande(String type, Map<String, List<String>> filtres, String regroupement, LocalDate du, LocalDate au,
                                      Integer joursGlissants) {
}
