package ca.vinaitsolution.vinamedic.decision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.decision.application.commande.TraiterAlerteCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.TraiterAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.util.UUID;

/**
 * Implémente le port publié en déléguant au cas d'utilisation du module (VM-12), qui vérifie la permission de traiter les
 * alertes ; un identifiant mal formé désigne une alerte introuvable.
 */
public class TraitementAlertesAdaptateur implements TraitementAlertes {

    private final TraiterAlerteGestionnaire traitement;

    public TraitementAlertesAdaptateur(TraiterAlerteGestionnaire traitement) {
        this.traitement = traitement;
    }

    @Override
    public void traiter(LocataireId locataire, String alerteId, String patientId, Modification modification) {
        traitement.traiter(new TraiterAlerteCommande(locataire, new AlerteId(uuid(alerteId)), new PatientRef(uuid(patientId)),
                modification));
    }

    private static UUID uuid(String texte) {
        try {
            return UUID.fromString(texte);
        } catch (IllegalArgumentException | NullPointerException illisible) {
            throw new AlerteIntrouvable();
        }
    }
}
