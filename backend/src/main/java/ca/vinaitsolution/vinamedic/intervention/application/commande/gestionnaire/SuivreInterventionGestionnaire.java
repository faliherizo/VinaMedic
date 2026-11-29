package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SuivreInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.service.Ecritures;
import ca.vinaitsolution.vinamedic.intervention.application.validator.SaisieInterventionValidator;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Suivi;

/** Ajoute un suivi daté à l'intervention (EF-13), sur la version lue (ADR 0040), et le consigne à la piste d'audit. */
public class SuivreInterventionGestionnaire {

    private final SaisieInterventionValidator validateur;
    private final Ecritures ecritures;

    public SuivreInterventionGestionnaire(SaisieInterventionValidator validateur, Ecritures ecritures) {
        this.validateur = validateur;
        this.ecritures = ecritures;
    }

    public VersionAgregat traiter(SuivreInterventionCommande commande) {
        Intervention intervention = ecritures.interventions().parId(commande.locataire(), commande.id())
                .orElseThrow(InterventionIntrouvable::new);
        Suivi suivi = validateur.suivi(commande.locataire(), commande.demande());
        intervention.suivre(suivi, ecritures.horloge().aujourdhui(), new Modification(commande.versionLue(), commande.auteur(),
                ecritures.horloge().maintenant()));
        ecritures.enregistrer(intervention);
        return intervention.revision().version();
    }
}
