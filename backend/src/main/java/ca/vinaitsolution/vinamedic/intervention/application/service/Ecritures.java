package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;

import java.util.Objects;

/**
 * Ce que partagent les écritures d'une intervention : le dépôt, la piste d'audit (événements publiés de façon synchrone), l'horloge
 * et l'unité de travail qui rend l'écriture et sa consignation indissociables (ADR 0012).
 */
public record Ecritures(InterventionRepository interventions, PublicateurEvenements publicateur, Horloge horloge,
                        UniteDeTravail unite) {

    public Ecritures {
        Objects.requireNonNull(interventions, "interventions");
        Objects.requireNonNull(publicateur, "publicateur");
        Objects.requireNonNull(horloge, "horloge");
        Objects.requireNonNull(unite, "unite");
    }

    /** Enregistre l'intervention modifiée et consigne ses entrées nouvelles, dans une même transaction. */
    public void enregistrer(Intervention intervention) {
        unite.executer(() -> {
            interventions.enregistrer(intervention);
            journaliser(intervention);
            return intervention;
        });
    }

    /** Publie, pour la piste d'audit, un événement par entrée nouvelle ; à appeler dans l'unité de travail de l'écriture. */
    public void journaliser(Intervention intervention) {
        intervention.evenements().forEach(publicateur::publier);
    }
}
