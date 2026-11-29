package ca.vinaitsolution.vinamedic.intervention.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;

import java.util.Optional;

/**
 * Interventions du tenant et leur historique en ajout seul (ADR 0051). L'écriture d'une intervention existante est conditionnelle à
 * la version chargée (ADR 0040) ; ses entrées nouvelles s'ajoutent dans la même transaction.
 */
public interface InterventionRepository {

    /** @throws ca.vinaitsolution.vinamedic.intervention.domaine.exception.AlerteDejaTraitee si l'alerte a déjà son intervention */
    void ajouter(Intervention intervention);

    void enregistrer(Intervention intervention);

    Optional<Intervention> parId(LocataireId locataire, InterventionId id);
}
