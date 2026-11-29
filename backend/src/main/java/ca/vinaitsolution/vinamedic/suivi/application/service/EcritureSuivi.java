package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;

import java.util.Objects;
import java.util.Optional;

/**
 * Écrit un changement de responsable et le publie dans la même unité de travail (CA-7) : le journal chaîné ({@code audit}) l'inscrit
 * de façon synchrone ; un échec de l'un annule l'autre.
 */
public record EcritureSuivi(SuiviUsagerRepository suivis, UniteDeTravail unite, PublicateurEvenements publicateur) {

    public EcritureSuivi {
        Objects.requireNonNull(suivis, "suivis");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(publicateur, "publicateur");
    }

    /** Ajoute le suivi (prise en charge, {@code versionLue} vide) ou l'enregistre sur la version lue (transfert). */
    public VersionAgregat appliquer(SuiviUsager.Changement changement, Optional<VersionAgregat> versionLue) {
        return unite.executer(() -> {
            versionLue.ifPresentOrElse(version -> suivis.enregistrer(changement.suivi(), version),
                    () -> suivis.ajouter(changement.suivi()));
            publicateur.publier(changement.evenement());
            return changement.suivi().revision().version();
        });
    }
}
