package ca.vinaitsolution.vinamedic.locataire.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.domaine.entite.Locataire;

import java.util.Optional;

public interface LocataireRepository {

    /** @throws ca.vinaitsolution.vinamedic.locataire.domaine.exception.CodeLocataireDejaUtilise si le code est déjà inscrit */
    void ajouter(Locataire locataire);

    void mettreAJour(Locataire locataire);

    Optional<Locataire> charger(LocataireId id);
}
