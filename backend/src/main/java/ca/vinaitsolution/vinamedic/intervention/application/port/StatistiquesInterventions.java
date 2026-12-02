package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CompteInterventionsVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Port publié au module {@code rapport} (VM-15, EF-07) : nombre d'interventions consignées dans la période, par type et par résultat
 * courant (absent : en attente), libellés des catalogues désignés ; filtrées par codes de type (vide : tous). Borné par les
 * catalogues du tenant.
 */
public interface StatistiquesInterventions {

    @ReferentielBorne
    List<CompteInterventionsVue> compter(LocataireId locataire, LocalDate du, LocalDate au, Set<String> types);
}
