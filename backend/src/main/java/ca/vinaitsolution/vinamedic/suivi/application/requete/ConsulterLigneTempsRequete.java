package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Ligne du temps d'un usager sur une fenêtre de jours civils (bornes facultatives), consultée par un acteur (VM-08). */
public record ConsulterLigneTempsRequete(LocataireId locataire, Acteur acteur, UUID patient, Optional<LocalDate> du,
                                         Optional<LocalDate> au) {

    public ConsulterLigneTempsRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
