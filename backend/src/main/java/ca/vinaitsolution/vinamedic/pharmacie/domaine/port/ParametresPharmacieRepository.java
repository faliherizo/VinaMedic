package ca.vinaitsolution.vinamedic.pharmacie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;

public interface ParametresPharmacieRepository {

    /** Les paramètres du tenant ; les paramètres initiaux (rien de désigné, version 0) s'il n'a encore rien désigné. */
    ParametresPharmacie charger(LocataireId locataire);

    /**
     * Enregistre la désignation et la révision si la version en base est encore {@code versionLue} ; sinon
     * {@link ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente} (ADR 0040).
     */
    void enregistrer(ParametresPharmacie parametres, VersionAgregat versionLue);
}
