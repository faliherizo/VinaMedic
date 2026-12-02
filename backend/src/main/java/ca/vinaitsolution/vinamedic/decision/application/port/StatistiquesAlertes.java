package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.CompteAlertesVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Port publié au module {@code rapport} (VM-15, EF-07) : nombre d'alertes du tenant par règle et par état, alertes devenues nouvelles
 * dans la période ; filtrées par codes de règle (vide : toutes). Borné par les règles du tenant (≤ 200) × les cinq états.
 */
public interface StatistiquesAlertes {

    @ReferentielBorne
    List<CompteAlertesVue> compter(LocataireId locataire, LocalDate du, LocalDate au, Set<String> regles);
}
