package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourPublieVue;

import java.time.LocalDate;
import java.util.List;

/**
 * Port publié de la ligne du temps (VM-08) : séjours d'un usager qui chevauchent des jours civils, en types neutres. Sortie
 * calculée sur les mouvements effectifs (une sortie annulée n'en est pas une) ; un usager mal formé vaut « aucun ».
 */
public interface SejoursPatient {

    /**
     * Séjours admis au plus tard le jour {@code au} et non sortis avant le jour {@code du}, par admission croissante, parmi les
     * {@value ReferentielBorne#MAXIMUM} plus récents de l'usager.
     */
    @ReferentielBorne
    List<SejourPublieVue> chevauchant(LocataireId locataire, String patientId, LocalDate du, LocalDate au);
}
