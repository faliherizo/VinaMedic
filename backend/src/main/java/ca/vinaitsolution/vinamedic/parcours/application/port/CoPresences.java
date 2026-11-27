package ca.vinaitsolution.vinamedic.parcours.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CoPresenceVue;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Port publié aux autres modules (ST-17) : patients présents dans une même unité que le patient index (UUID textuel), sur leurs
 * intervalles communs bornés à la période ; mouvements annulés ignorés, présence en cours prolongée jusqu'à la fin de la période.
 */
public interface CoPresences {

    @ReferentielBorne
    List<CoPresenceVue> coPresences(LocataireId locataire, String patientIndex, Periode periode);

    /** Période de recherche : début inclus, fin exclue. */
    record Periode(LocalDateTime debut, LocalDateTime fin) {
    }
}
