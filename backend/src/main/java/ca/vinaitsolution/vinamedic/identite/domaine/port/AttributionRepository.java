package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AttributionId;

import java.util.Optional;

public interface AttributionRepository {

    /** @throws ca.vinaitsolution.vinamedic.identite.domaine.exception.AttributionDejaExistante si le même rôle est déjà attribué avec la même portée */
    void ajouter(Attribution attribution);

    void retirer(Attribution attribution);

    Optional<Attribution> charger(LocataireId locataire, AttributionId id);
}
