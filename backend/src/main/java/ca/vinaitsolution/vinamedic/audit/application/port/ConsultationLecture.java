package ca.vinaitsolution.vinamedic.audit.application.port;

import ca.vinaitsolution.vinamedic.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinamedic.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Journal des consultations sensibles du tenant, du plus récent au plus ancien. */
public interface ConsultationLecture {

    Page<ConsultationVue> lister(LocataireId locataire, CriteresConsultations criteres, Pagination pagination);
}
