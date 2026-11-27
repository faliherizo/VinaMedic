package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;


public interface LaboratoireLecture {

    /** Résultats du patient, les plus récemment reçus d'abord, chacun avec toutes ses versions. */
    Page<ResultatVue> resultats(LocataireId locataire, PatientRef patient, Pagination pagination);
}
