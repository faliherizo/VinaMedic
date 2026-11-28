package ca.vinaitsolution.vinamedic.suivi.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * La ligne du temps d'un usager va être divulguée (VM-08, EF-34). Publié avant toute lecture clinique : le module audit le
 * consigne de façon synchrone, et s'il échoue rien n'est rendu. Types neutres seulement (UUID, dates).
 */
public record LigneTempsConsultee(LocataireId locataire, Acteur acteur, UUID patient, LocalDate du, LocalDate au)
        implements EvenementDomaine {

    public LigneTempsConsultee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
