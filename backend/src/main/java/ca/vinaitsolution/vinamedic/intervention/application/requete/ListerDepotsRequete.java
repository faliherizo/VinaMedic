package ca.vinaitsolution.vinamedic.intervention.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresDepots;

import java.util.Objects;

/** Dépôts du tenant, filtrés et paginés (VM-13c). */
public record ListerDepotsRequete(LocataireId locataire, CriteresDepots criteres, Pagination pagination) {

    public ListerDepotsRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(criteres, "criteres");
        Objects.requireNonNull(pagination, "pagination");
    }
}
