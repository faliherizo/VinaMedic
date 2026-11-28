package ca.vinaitsolution.vinamedic.pharmacie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;

import java.util.Optional;

/** Historique des administrations en ajout seul : aucune mise à jour ni suppression n'est exposée (ADR 0042). */
public interface AdministrationRepository {

    /**
     * La ligne en vigueur (ajout ou remplacement non clos) de cette administration chez la source, s'il y en a une.
     *
     * @throws ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HistoriqueIncoherent s'il y en a plus d'une
     */
    Optional<Administration> enVigueur(LocataireId locataire, OrigineAdministration.CleSource cle);

    /** Un ajout de cette administration a-t-il déjà été reçu, même clos depuis ? */
    boolean estDejaRecue(LocataireId locataire, OrigineAdministration.CleSource cle);

    /**
     * Ajoute la ligne.
     *
     * @throws ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.ReceptionConcurrente second ajout de la même administration,
     *         ou clôture d'une ligne déjà close (unicités en base)
     */
    void ajouter(Administration administration);
}
