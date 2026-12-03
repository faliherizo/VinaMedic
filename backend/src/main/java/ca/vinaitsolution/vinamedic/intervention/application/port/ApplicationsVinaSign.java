package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ApplicationVinaSignVue;

import java.util.Optional;

/** Application VinaSign déclarée au coffre pour le tenant (VM-13e, ADR 0062) ; jamais sa clé. */
public interface ApplicationsVinaSign {

    Optional<ApplicationVinaSignVue> application(LocataireId locataire);
}
