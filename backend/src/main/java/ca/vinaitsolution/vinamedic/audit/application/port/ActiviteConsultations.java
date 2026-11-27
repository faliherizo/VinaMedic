package ca.vinaitsolution.vinamedic.audit.application.port;

import ca.vinaitsolution.vinamedic.audit.application.vue.ActiviteActeurVue;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.Instant;

/** Port publié à la détection d'accès anormal (ST-12 a) : activité d'un acteur, d'une nature de consultation, depuis un instant. */
public interface ActiviteConsultations {

    ActiviteActeurVue activite(LocataireId locataire, String acteur, String nature, Instant depuis);
}
