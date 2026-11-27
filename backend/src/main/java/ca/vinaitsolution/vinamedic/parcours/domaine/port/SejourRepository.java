package ca.vinaitsolution.vinamedic.parcours.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;

import java.util.Optional;

public interface SejourRepository {

    /** @throws ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourDejaExistant si le numéro de visite existe déjà dans l'installation */
    void ajouter(Sejour sejour);

    void mettreAJour(Sejour sejour);

    Optional<Sejour> parNumero(LocataireId locataire, InstallationRef installation, NumeroVisite numero);
}
