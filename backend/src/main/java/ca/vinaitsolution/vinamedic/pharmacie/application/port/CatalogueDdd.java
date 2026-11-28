package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.CatalogueDddVue;


/**
 * Port publié à {@code consommation} (VM-07) : tout le référentiel des antimicrobiens du tenant (au plus {@value #MAXIMUM}
 * molécules), chacun avec ses DDD de référence datées par voie (ADR 0041), en deux lectures indexées, triées par code.
 */
public interface CatalogueDdd {

    int MAXIMUM = 5_000;

    /** Au-delà de {@value #MAXIMUM} molécules, le lot est marqué {@code depasse} : jamais une troncature invisible. */
    CatalogueDddVue antimicrobiens(LocataireId locataire);
}
