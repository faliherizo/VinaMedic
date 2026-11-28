package ca.vinaitsolution.vinamedic.microbiologie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;

/** Lecture des antibiogrammes (CQRS, ADR 0003), sans agrégat. */
public interface AntibiogrammeLecture {

    /** Antibiogrammes de l'usager, les plus récemment reçus d'abord, chacun avec toutes ses versions. */
    Page<AntibiogrammeVue> duPatient(LocataireId locataire, PatientRef patient, Pagination pagination);
}
