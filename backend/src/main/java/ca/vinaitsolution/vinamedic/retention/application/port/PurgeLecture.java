package ca.vinaitsolution.vinamedic.retention.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.retention.application.vue.PurgeVue;

/** Registre des purges du tenant, de la plus récente à la plus ancienne. */
public interface PurgeLecture {

    Page<PurgeVue> lister(LocataireId locataire, Pagination pagination);
}
