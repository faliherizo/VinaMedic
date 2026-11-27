package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AxeSejourVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PeriodePresenceVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceAxeVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ValeurAxeVue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (ST-16 b, ADR 0027) : attributs des séjours selon un axe et patients-jours par valeur de l'axe, pour
 * ventiler un taux sans qu'aucun autre module ne lise les tables du parcours. Spécialités traduites à la lecture, une fois par code.
 */
public interface VentilationSejours {

    /** Plafond de séjours distincts d'un calcul (ADR 0027) : au-delà, l'appelant refuse le calcul. */
    int SEJOURS_MAXIMAUX = 20_000;

    /** Valeur de l'axe de chaque séjour du tenant qui en porte une ; absents : séjour inconnu, d'un autre tenant ou sans valeur. */
    Map<UUID, ValeurAxeVue> valeurs(LocataireId locataire, AxeSejourVue axe, Set<UUID> sejours);

    /** Patients-jours de l'installation sur la période, par valeur de l'axe ; les séjours sans valeur ne figurent pas. */
    List<PresenceAxeVue> patientsJours(LocataireId locataire, AxeSejourVue axe, PeriodePresenceVue periode);
}
