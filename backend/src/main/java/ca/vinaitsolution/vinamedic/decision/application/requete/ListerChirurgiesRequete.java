package ca.vinaitsolution.vinamedic.decision.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.Optional;

/** Cas chirurgicaux du tenant, d'un usager ou d'une période d'incision, paginés. */
public record ListerChirurgiesRequete(LocataireId locataire, Optional<PatientRef> patient, Optional<LocalDate> du,
                                      Optional<LocalDate> au, Pagination pagination) {
}
