package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;

import java.time.LocalDate;
import java.util.Optional;

/** Lecture des alertes du tenant (CQRS : vues, jamais l'agrégat). */
public interface AlerteLecture {

    Page<AlerteVue> lister(LocataireId locataire, CriteresAlertes criteres);

    /** {@code jour} : jour de l'horloge, pour « nouvelle du jour ». */
    Optional<AlerteVue> parId(LocataireId locataire, AlerteId id, LocalDate jour);
}
