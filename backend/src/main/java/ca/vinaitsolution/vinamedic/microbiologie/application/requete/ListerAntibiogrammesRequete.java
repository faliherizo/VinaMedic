package ca.vinaitsolution.vinamedic.microbiologie.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/** Antibiogrammes d'un usager, paginés. */
public record ListerAntibiogrammesRequete(LocataireId locataire, UUID patient, Pagination pagination) {

    public ListerAntibiogrammesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(pagination, "pagination");
    }
}
