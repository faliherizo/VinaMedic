package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Une intervention, son état courant et tout son historique par rang (ajout seul). */
public record InterventionReponse(UUID id, UUID patientId, UUID alerteId, LocalDate du, ValeurInterventionReponse type,
                                  ValeurInterventionReponse resultat, String recommandation, Instant consigneeLe,
                                  String consigneePar, LocalDate dernierSuiviDu, int entrees, long version,
                                  List<EntreeInterventionReponse> historique) {
}
