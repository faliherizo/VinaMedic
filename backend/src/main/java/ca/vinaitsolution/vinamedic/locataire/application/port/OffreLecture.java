package ca.vinaitsolution.vinamedic.locataire.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.annotation.RegistrePlateforme;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.application.vue.OffreVue;

import java.util.List;
import java.util.Optional;

/** Lecture du catalogue des offres (ADR 0020), en portée plateforme. */
@RegistrePlateforme
public interface OffreLecture {

    /** Offres triées par code, au plus {@link ReferentielBorne#MAXIMUM}. */
    @ReferentielBorne
    List<OffreVue> toutes();

    /** Offre souscrite par le tenant ; absente s'il n'en a pas. */
    Optional<OffreVue> souscrite(LocataireId locataire);
}
