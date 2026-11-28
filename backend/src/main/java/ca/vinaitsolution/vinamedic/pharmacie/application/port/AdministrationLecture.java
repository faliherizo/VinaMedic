package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeJours;

/** Lecture de l'écran (CQRS) : administrations d'un usager avec leur état, de la plus récente à la plus ancienne. */
public interface AdministrationLecture {

    Page<AdministrationVue> duPatient(LocataireId locataire, PatientRef patient, PeriodeJours periode, Pagination pagination);
}
