package ca.vinaitsolution.vinamedic.patient.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.vue.IdentifiantEnClairVue;

import java.util.List;
import java.util.Optional;

/**
 * Port publié à l'export de portabilité (MT-09 a, ADR 0016) : identifiants du tenant déchiffrés, par ordre d'identifiant, après
 * {@code apres} (exclu), au plus {@value #LOT_MAXIMAL}. L'appelant a vérifié la permission et consigné la divulgation.
 */
public interface IdentifiantsEnClair {

    int LOT_MAXIMAL = 1000;

    List<IdentifiantEnClairVue> suivants(LocataireId locataire, Optional<String> apres, int limite);
}
