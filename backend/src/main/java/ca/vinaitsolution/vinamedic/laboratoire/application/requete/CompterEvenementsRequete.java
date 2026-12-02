package ca.vinaitsolution.vinamedic.laboratoire.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.EvenementsLaboratoire;

import java.time.LocalDate;
import java.util.Objects;

/** Événements positifs à compter sur une période (jours inclus) et un périmètre (VM-16b). */
public record CompterEvenementsRequete(LocataireId locataire, LocalDate du, LocalDate au, EvenementsLaboratoire.Criteres criteres) {

    public CompterEvenementsRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        Objects.requireNonNull(criteres, "criteres");
    }
}
