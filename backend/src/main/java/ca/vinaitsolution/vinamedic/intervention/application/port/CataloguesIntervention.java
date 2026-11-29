package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;

import java.util.List;

/**
 * Types et résultats d'intervention (ADR 0005, ADR 0052) : valeurs des catalogues que le tenant désigne pour les rôles
 * {@value #TYPES} et {@value #RESULTATS}, par ordre puis code ; vide si le rôle n'est pas désigné.
 */
public interface CataloguesIntervention {

    String TYPES = "intervention.types";
    String RESULTATS = "intervention.resultats";

    /** Les deux catalogues sont-ils désignés ? */
    boolean sontDesignes(LocataireId locataire);

    @ReferentielBorne
    List<ValeurInterventionVue> types(LocataireId locataire);

    @ReferentielBorne
    List<ValeurInterventionVue> resultats(LocataireId locataire);
}
