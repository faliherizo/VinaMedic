package ca.vinaitsolution.vinamedic.intervention.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;

/**
 * Une stratégie de signature est-elle utilisable par le tenant (VM-13e, ADR 0062) ? Le choix d'une stratégie inutilisable est refusé
 * plutôt que de faire échouer chaque signature ensuite.
 */
public interface DisponibiliteSignature {

    /** Rien si la stratégie est utilisable ; sinon l'exception métier qui dit pourquoi (certificat absent, VinaSign non configuré). */
    void exigerDisponible(LocataireId locataire, StrategieSignature strategie);
}
