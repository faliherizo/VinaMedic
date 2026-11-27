package ca.vinaitsolution.vinamedic.retention.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.retention.domaine.entite.DureesRetention;

/** Politique de rétention du tenant : une par tenant, aucune durée par défaut. */
public interface DureesRetentionRepository {

    DureesRetention charger(LocataireId locataire);

    void enregistrer(DureesRetention politique);
}
