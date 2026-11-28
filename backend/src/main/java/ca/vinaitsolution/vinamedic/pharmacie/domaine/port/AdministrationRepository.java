package ca.vinaitsolution.vinamedic.pharmacie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;

import java.util.Optional;

/** Historique des administrations en ajout seul : aucune mise à jour ni suppression n'est exposée (ADR 0042). */
public interface AdministrationRepository {

    /** La ligne en vigueur (ajout ou remplacement non clos) de cette administration chez la source, s'il y en a une. */
    Optional<Administration> enVigueur(LocataireId locataire, String systemeSource, String identifiantSource);

    /** Ajoute la ligne ; une ligne qui en clôt une déjà close échoue (clôture unique en base). */
    void ajouter(Administration administration);
}
