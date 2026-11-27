package ca.vinaitsolution.vinamedic.pharmacie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;

public interface ParametresPharmacieRepository {

    /** Les paramètres du tenant ; les paramètres initiaux (rien de désigné) s'il n'a encore rien désigné. */
    ParametresPharmacie charger(LocataireId locataire);

    void enregistrer(ParametresPharmacie parametres);
}
