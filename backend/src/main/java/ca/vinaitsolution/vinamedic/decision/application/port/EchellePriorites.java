package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.PrioriteVue;

import java.util.List;

/**
 * Échelle de priorité des alertes (EF-11 : priorité configurable) : valeurs en vigueur du catalogue que le tenant désigne pour
 * le rôle {@value #ROLE}, par ordre (1 = la plus urgente). Vide si aucun catalogue n'est désigné.
 */
public interface EchellePriorites {

    String ROLE = "decision.priorites";

    boolean estDesignee(LocataireId locataire);

    @ReferentielBorne
    List<PrioriteVue> priorites(LocataireId locataire);
}
