package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.vue.CodeRegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;

import java.util.List;
import java.util.Optional;

/** Lecture des règles du tenant, triées par code, avec leurs versions (sujets des auteurs, résolus par l'application). */
public interface RegleLecture {

    Page<RegleVue> lister(LocataireId locataire, Pagination pagination);

    Optional<RegleVue> parId(LocataireId locataire, RegleId id);

    /** Codes et noms des règles du tenant, par code (choix du filtre des alertes, VM-26) ; au plus {@value ReferentielBorne#MAXIMUM}. */
    @ReferentielBorne
    List<CodeRegleVue> codes(LocataireId locataire);
}
