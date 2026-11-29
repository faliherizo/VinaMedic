package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CorrigerInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.service.Ecritures;
import ca.vinaitsolution.vinamedic.intervention.application.validator.SaisieInterventionValidator;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Correction;

/**
 * Corrige l'intervention par une entrée motivée (ADR 0051) : l'entrée corrigée reste dans l'historique ; écriture sur la version
 * lue (ADR 0040), consignée à la piste d'audit.
 */
public class CorrigerInterventionGestionnaire {

    private final SaisieInterventionValidator validateur;
    private final Ecritures ecritures;

    public CorrigerInterventionGestionnaire(SaisieInterventionValidator validateur, Ecritures ecritures) {
        this.validateur = validateur;
        this.ecritures = ecritures;
    }

    public VersionAgregat traiter(CorrigerInterventionCommande commande) {
        Intervention intervention = ecritures.interventions().parId(commande.locataire(), commande.id())
                .orElseThrow(InterventionIntrouvable::new);
        Correction correction = validateur.correction(commande.locataire(), commande.demande());
        intervention.corriger(correction, ecritures.horloge().aujourdhui(), new Modification(commande.versionLue(), commande.auteur(),
                ecritures.horloge().maintenant()));
        ecritures.enregistrer(intervention);
        return intervention.revision().version();
    }
}
