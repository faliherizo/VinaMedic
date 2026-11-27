package ca.vinaitsolution.vinamedic.referentiel.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;

import java.time.LocalDate;
import java.util.Optional;

/** Sans date, toutes les correspondances (historique compris) ; avec une date, celles en vigueur ce jour-là. */
public record ListerCorrespondancesRequete(LocataireId locataire, CatalogueId catalogue,
                                           Optional<LocalDate> enVigueurLe, Pagination pagination) {
}
