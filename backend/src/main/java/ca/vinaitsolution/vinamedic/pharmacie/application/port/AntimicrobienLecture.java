package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;

import java.time.LocalDate;

/** Lecture paginée des antimicrobiens du tenant, triés par code ; l'état est calculé à la date de référence. */
public interface AntimicrobienLecture {

    Page<AntimicrobienVue> lister(LocataireId locataire, LocalDate reference, Pagination pagination);
}
