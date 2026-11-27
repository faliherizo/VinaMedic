package ca.vinaitsolution.vinamedic.integration.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;

import java.util.Optional;

public interface ConnecteurRepository {

    /** @throws ca.vinaitsolution.vinamedic.integration.domaine.exception.CodeConnecteurDejaUtilise si le code est pris dans le tenant */
    void ajouter(Connecteur connecteur);

    void mettreAJour(Connecteur connecteur);

    Optional<Connecteur> charger(LocataireId locataire, ConnecteurId id);

    Optional<Connecteur> parCode(LocataireId locataire, CodeConnecteur code);
}
