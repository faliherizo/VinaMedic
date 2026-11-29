package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;

import java.util.Optional;

/** Lectures des interventions (CQRS, ADR 0003) : sans agrégat, auteurs en sujets et valeurs en codes (habillées ensuite). */
public interface InterventionLecture {

    /** De la plus récente à la plus ancienne consignation, puis par identifiant. */
    Page<InterventionResumeVue> lister(LocataireId locataire, CriteresInterventions criteres, Pagination pagination);

    Optional<InterventionVue> parId(LocataireId locataire, InterventionId id);
}
