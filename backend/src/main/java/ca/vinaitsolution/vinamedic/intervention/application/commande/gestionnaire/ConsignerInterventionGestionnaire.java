package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.VersionRequise;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ConsignerInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.service.Ecritures;
import ca.vinaitsolution.vinamedic.intervention.application.validator.SaisieInterventionValidator;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.AlerteRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EntreeHistorique;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Saisie;

import java.time.Instant;

/**
 * Consigne une intervention (EF-13). En réponse à une alerte, l'alerte de cet usager est close « traitée » sur la version lue
 * (port publié de decision) dans la même unité de travail que l'ajout de l'intervention et sa piste d'audit : un refus de l'alerte
 * (introuvable, close, modifiée entre-temps) annule tout (ADR 0051).
 */
public class ConsignerInterventionGestionnaire {

    private final SaisieInterventionValidator validateur;
    private final Ecritures ecritures;
    private final TraitementAlertes alertes;
    private final GenerateurIdentifiant generateur;

    public ConsignerInterventionGestionnaire(SaisieInterventionValidator validateur, Ecritures ecritures, TraitementAlertes alertes,
                                             GenerateurIdentifiant generateur) {
        this.validateur = validateur;
        this.ecritures = ecritures;
        this.alertes = alertes;
        this.generateur = generateur;
    }

    public InterventionId traiter(ConsignerInterventionCommande commande) {
        ConsignerInterventionCommande.Demande demande = commande.demande();
        if (demande.alerteId().isPresent() && commande.versionAlerte().isEmpty()) {
            throw new VersionRequise();
        }
        Saisie saisie = validateur.consignation(commande.locataire(), demande);
        Instant maintenant = ecritures.horloge().maintenant();
        Intervention intervention = Intervention.consigner(new Intervention.Identite(new InterventionId(generateur.nouveau()),
                commande.locataire(), new PatientRef(demande.patientId()), demande.alerteId().map(AlerteRef::new)), saisie,
                new EntreeHistorique.Ecriture(maintenant, commande.auteur()), ecritures.horloge().aujourdhui());
        return ecritures.unite().executer(() -> {
            demande.alerteId().ifPresent(alerte -> alertes.traiter(commande.locataire(), alerte.toString(),
                    demande.patientId().toString(), new Modification(commande.versionAlerte().orElseThrow(), commande.auteur(),
                            maintenant)));
            ecritures.interventions().ajouter(intervention);
            ecritures.journaliser(intervention);
            return intervention.id();
        });
    }
}
