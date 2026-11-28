package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

/**
 * Version d'une règle : stratégie, paramètres, priorité, date d'effet, suggestion, délai de réarmement, activité, statut
 * ({@code BROUILLON|APPROUVEE|REFUSEE}), rédacteur et décideur nommés (absents si aucun compte ne porte leur sujet), motif de
 * refus, et si elle est en vigueur aujourd'hui.
 */
public record VersionRegleReponse(int numero, String strategie, Map<String, String> parametres, String priorite,
                                  LocalDate effetDu, Map<String, String> suggestion, int delaiRearmementJours, boolean estActive,
                                  String statut, String redigePar, Instant redigeLe, String decidePar, Instant decideLe,
                                  String motifRefus, boolean estEnVigueur) {
}
