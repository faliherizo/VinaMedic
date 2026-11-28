package ca.vinaitsolution.vinamedic.consommation.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.vue.AntibiotiquesInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreInfectionVue;

import java.util.Optional;

/**
 * Port publié aux modules {@code rapport} (VM-15, VM-16) et {@code decision} (VM-10) : le calcul de consommation de VM-07,
 * unique, servi aussi à l'écran (ADR 0047). Des critères invalides lèvent la {@code ValidationEchouee} nommant le champ ; un
 * volume excessif lève {@code VolumeDepasse}.
 */
public interface ConsommationAntimicrobiens {

    /** DDD, DOT, LOT d'une population et d'une période, ventilés selon les axes ; lignes toutes rendues (au plus 10 000). */
    ConsommationVue calculer(LocataireId locataire, CriteresConsommationVue criteres);

    /** Antibiotiques reçus par un usager (UUID textuel) avant et pendant un épisode (EF-26) ; vide si l'usager est inconnu. */
    Optional<AntibiotiquesInfectionVue> autourDeLEpisode(LocataireId locataire, String patientId, FenetreInfectionVue fenetre);
}
