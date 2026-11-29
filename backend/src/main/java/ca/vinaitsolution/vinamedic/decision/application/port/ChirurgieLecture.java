package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresChirurgies;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;

import java.util.Optional;

/** Lecture des cas chirurgicaux du tenant (CQRS : vues, jamais l'agrégat), incision la plus récente d'abord. */
public interface ChirurgieLecture {

    Page<ChirurgieVue> lister(LocataireId locataire, CriteresChirurgies criteres);

    Optional<ChirurgieVue> lire(LocataireId locataire, ChirurgieId id);
}
