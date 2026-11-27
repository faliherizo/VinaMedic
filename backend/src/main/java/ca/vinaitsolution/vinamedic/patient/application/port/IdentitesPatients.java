package ca.vinaitsolution.vinamedic.patient.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.vue.IdentiteVue;

import java.util.List;
import java.util.Set;

/**
 * Port publié aux autres modules (ST-08) : identités des patients (UUID textuels) d'un export nominatif. Le module appelant doit
 * avoir vérifié la permission et consigné la divulgation au journal de consultation ; au plus {@value #BORNE} patients.
 */
public interface IdentitesPatients {

    int BORNE = 1000;

    List<IdentiteVue> identites(LocataireId locataire, Set<String> patients);
}
