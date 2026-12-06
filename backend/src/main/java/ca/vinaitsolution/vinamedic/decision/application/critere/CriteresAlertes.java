package ca.vinaitsolution.vinamedic.decision.application.critere;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.FiltresAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Filtres de la liste des alertes (EF-11, EF-04) : filtres combinés (états, priorités, règles), nouvelles du jour seulement, usager ;
 * {@code parmiUsagers} est l'ensemble d'usagers que le filtre d'unité a résolu (absent : aucun filtre d'unité ; présent et vide :
 * aucun usager ne répond). {@code jour} est celui de l'horloge (« nouvelle du jour »). Tri : rang de priorité, puis dernier constat le
 * plus récent, puis identifiant.
 */
public record CriteresAlertes(FiltresAlertes filtres, boolean nouvellesDuJour, Optional<PatientRef> patient,
                              Optional<Set<PatientRef>> parmiUsagers, LocalDate jour, Pagination pagination) {

    public CriteresAlertes {
        Objects.requireNonNull(filtres, "filtres");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(pagination, "pagination");
        parmiUsagers = parmiUsagers.map(Set::copyOf);
    }

    /** Toutes les alertes, ou celles d'un usager, sans autre filtre. */
    public static CriteresAlertes deLUsager(Optional<PatientRef> patient, LocalDate jour, Pagination pagination) {
        return new CriteresAlertes(FiltresAlertes.AUCUN, false, patient, Optional.empty(), jour, pagination);
    }

    /** L'usager répond-il au filtre d'unité résolu ? */
    public boolean retientUsager(PatientRef usager) {
        return parmiUsagers.map(usagers -> usagers.contains(usager)).orElse(true);
    }
}
