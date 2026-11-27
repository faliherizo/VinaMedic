package ca.vinaitsolution.vinamedic.locataire.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.domaine.entite.DemandeDestruction;

import java.util.Optional;

/** Demandes et attestations de destruction (registre de la plateforme, portée plateforme). */
public interface DestructionRepository {

    Optional<DemandeDestruction> charger(LocataireId locataire);

    void ajouter(DemandeDestruction demande);

    void attester(DemandeDestruction demande);
}
