package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresSession;

import java.util.Optional;

public interface ParametresSessionRepository {

    void enregistrer(ParametresSession parametres);

    Optional<ParametresSession> charger(LocataireId locataire);
}
