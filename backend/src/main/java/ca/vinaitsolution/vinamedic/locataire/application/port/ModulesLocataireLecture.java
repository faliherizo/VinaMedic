package ca.vinaitsolution.vinamedic.locataire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.Set;

/** Codes des modules désactivés d'un tenant ; vide si le tenant n'est pas inscrit. */
public interface ModulesLocataireLecture {

    Optional<Set<String>> inactifs(LocataireId locataire);
}
