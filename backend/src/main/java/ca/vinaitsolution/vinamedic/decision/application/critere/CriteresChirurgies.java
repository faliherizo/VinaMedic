package ca.vinaitsolution.vinamedic.decision.application.critere;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Filtres de la liste des cas chirurgicaux : usager, jours d'incision du … au … inclus. Tri : incision décroissante, identifiant. */
public record CriteresChirurgies(Optional<PatientRef> patient, Optional<LocalDate> du, Optional<LocalDate> au,
                                 Pagination pagination) {

    public CriteresChirurgies {
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        Objects.requireNonNull(pagination, "pagination");
    }
}
