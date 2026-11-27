package ca.vinaitsolution.vinamedic.locataire.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.domaine.entite.FournisseurIdentite;

import java.util.Optional;

public interface FournisseurIdentiteRepository {

    /**
     * @throws ca.vinaitsolution.vinamedic.locataire.domaine.exception.LocataireIntrouvable si le tenant n'est pas inscrit
     * @throws ca.vinaitsolution.vinamedic.locataire.domaine.exception.EmetteurDejaUtilise si un autre tenant a cet émetteur
     */
    void enregistrer(FournisseurIdentite fournisseur);

    Optional<FournisseurIdentite> charger(LocataireId locataire);
}
