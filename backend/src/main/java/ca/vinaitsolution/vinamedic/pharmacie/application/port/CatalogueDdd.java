package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;

import java.util.List;

/**
 * Port publié à {@code consommation} (VM-07) : tout le référentiel des antimicrobiens du tenant (au plus {@value #MAXIMUM}
 * molécules), chacun avec ses DDD de référence datées par voie (ADR 0041), en deux lectures indexées, triées par code.
 */
public interface CatalogueDdd {

    int MAXIMUM = 5_000;

    List<AntimicrobienDddVue> antimicrobiens(LocataireId locataire);
}
