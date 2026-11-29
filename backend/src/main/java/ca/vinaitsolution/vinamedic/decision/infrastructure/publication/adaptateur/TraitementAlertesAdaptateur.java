package ca.vinaitsolution.vinamedic.decision.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.decision.application.commande.TraiterAlerteCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.TraiterAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.TraitementAlerteInterdit;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Implémente le port publié en déléguant au cas d'utilisation du module (VM-12). Clore une alerte exige
 * {@code decision.alertes.traiter}, comme toute autre transition d'une alerte (refus par défaut : 403) ; un identifiant mal formé
 * désigne une alerte introuvable.
 */
public class TraitementAlertesAdaptateur implements TraitementAlertes {

    private final TraiterAlerteGestionnaire traitement;
    private final BooleanSupplier estAutorise;

    public TraitementAlertesAdaptateur(TraiterAlerteGestionnaire traitement, BooleanSupplier estAutorise) {
        this.traitement = traitement;
        this.estAutorise = estAutorise;
    }

    @Override
    public void traiter(LocataireId locataire, String alerteId, String patientId, Modification modification) {
        if (!estAutorise.getAsBoolean()) {
            throw new TraitementAlerteInterdit();
        }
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
