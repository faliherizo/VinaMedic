package ca.vinaitsolution.vinamedic.integration.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.vue.LotMigrationVue;

/** Rapports des lots de migration du tenant, du plus récent au plus ancien (ST-10). */
public interface LotMigrationLecture {

    Page<LotMigrationVue> lots(LocataireId locataire, Pagination pagination);
}
