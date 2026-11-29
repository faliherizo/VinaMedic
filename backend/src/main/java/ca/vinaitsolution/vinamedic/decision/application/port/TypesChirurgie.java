package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;

import java.util.List;

/**
 * Types de chirurgie du tenant (VM-11, ADR 0005 : donnée, jamais une liste du code) : valeurs en vigueur du catalogue que le tenant
 * désigne pour le rôle {@value #ROLE}, par ordre puis code. Vide si aucun catalogue n'est désigné.
 */
public interface TypesChirurgie {

    String ROLE = "decision.types-chirurgie";

    @ReferentielBorne
    List<TypeChirurgieVue> types(LocataireId locataire);
}
