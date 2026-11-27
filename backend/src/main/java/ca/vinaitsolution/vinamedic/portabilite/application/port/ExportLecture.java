package ca.vinaitsolution.vinamedic.portabilite.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.portabilite.application.vue.ExportVue;

/** Registre des exports du tenant, du plus récent au plus ancien. */
public interface ExportLecture {

    Page<ExportVue> lister(LocataireId locataire, Pagination pagination);
}
