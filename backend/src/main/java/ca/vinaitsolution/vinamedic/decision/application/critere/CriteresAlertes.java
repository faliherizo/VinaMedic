package ca.vinaitsolution.vinamedic.decision.application.critere;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Filtres de la liste des alertes (EF-11) : état, code de priorité, nouvelles du jour seulement, usager ; {@code jour} est celui
 * de l'horloge (« nouvelle du jour »). Tri : rang de priorité, puis dernier constat le plus récent, puis identifiant.
 */
public record CriteresAlertes(Optional<EtatAlerte> etat, Optional<String> priorite, boolean nouvellesDuJour,
                              Optional<PatientRef> patient, LocalDate jour, Pagination pagination) {

    public CriteresAlertes {
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(priorite, "priorite");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(pagination, "pagination");
    }
}
