package ca.vinaitsolution.vinamedic.locataire.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;

/**
 * Port publié aux traitements planifiés des autres modules (MT-08) : tenants actifs (UUID textuels), page par page, lus dans la
 * portée plateforme que seul ce module emploie (ADR 0011). Chaque traitement agit ensuite tenant par tenant, sous sa RLS.
 */
public interface RepertoireLocatairesActifs {

    Page<String> actifs(Pagination pagination);
}
