package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Écriture d'une intervention, commune aux trois commandes : horodatage, lecture de l'agrégat à modifier, puis enregistrement et
 * piste d'audit (un événement par entrée nouvelle, publié de façon synchrone) rendus indissociables par l'unité de travail
 * (ADR 0012). Les collaborateurs restent privés : un gestionnaire ne peut pas enregistrer sans consigner.
 */
public final class Ecritures {

    private final InterventionRepository interventions;
    private final PublicateurEvenements publicateur;
    private final Horloge horloge;
    private final UniteDeTravail unite;

    public Ecritures(InterventionRepository interventions, PublicateurEvenements publicateur, Horloge horloge, UniteDeTravail unite) {
        this.interventions = Objects.requireNonNull(interventions, "interventions");
        this.publicateur = Objects.requireNonNull(publicateur, "publicateur");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.unite = Objects.requireNonNull(unite, "unite");
    }

    public Instant maintenant() {
        return horloge.maintenant();
    }

    public LocalDate aujourdhui() {
        return horloge.aujourdhui();
    }

    /** L'intervention du tenant ; une intervention d'un autre tenant est introuvable (404). */
    public Intervention charger(LocataireId locataire, InterventionId id) {
        return interventions.parId(locataire, id).orElseThrow(InterventionIntrouvable::new);
    }

    /** Ajoute l'intervention nouvelle après son effet préalable, dans une même transaction : un refus de l'effet annule tout. */
    public void ajouter(Intervention intervention, Runnable prealable) {
        unite.executer(() -> {
            prealable.run();
            interventions.ajouter(intervention);
            journaliser(intervention);
            return intervention;
        });
    }

    /** Enregistre l'intervention modifiée et consigne ses entrées nouvelles, dans une même transaction. */
    public void enregistrer(Intervention intervention) {
        unite.executer(() -> {
            interventions.enregistrer(intervention);
            journaliser(intervention);
            return intervention;
        });
    }

    private void journaliser(Intervention intervention) {
        intervention.evenements().forEach(publicateur::publier);
    }
}
