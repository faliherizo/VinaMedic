package ca.vinaitsolution.vinamedic.laboratoire.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;

public interface ParametresLaboratoireRepository {

    /** Les paramètres du tenant ; les paramètres initiaux s'il n'a encore rien désigné. */
    ParametresLaboratoire charger(LocataireId locataire);

    void enregistrer(ParametresLaboratoire parametres);
}
