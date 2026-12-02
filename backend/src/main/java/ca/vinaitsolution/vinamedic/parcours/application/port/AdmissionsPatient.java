package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionEnCoursVue;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Port publié à l'impression d'une note (VM-13, EF-16) : numéro de visite (admission) et installation du séjour de l'usager en cours
 * à ce moment, le plus récent s'il y en a plusieurs. Vide : aucun séjour en cours.
 */
public interface AdmissionsPatient {

    /** Usager en UUID textuel ; moment au fuseau de la plateforme. */
    Optional<AdmissionEnCoursVue> enCoursLe(LocataireId locataire, String patient, LocalDateTime moment);
}
