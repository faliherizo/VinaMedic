package ca.vinaitsolution.vinamedic.organisation.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.InstallationId;

import java.util.Optional;

public interface InstallationRepository {

    /** @throws ca.vinaitsolution.vinamedic.organisation.domaine.exception.CodeDejaUtilise si le code est pris dans le tenant */
    void ajouter(Installation installation);

    void mettreAJour(Installation installation);

    Optional<Installation> charger(LocataireId locataire, InstallationId id);
}
