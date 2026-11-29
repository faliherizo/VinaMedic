package ca.vinaitsolution.vinamedic.suivi.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Le suivi d'un usager change de responsable (VM-09, EF-17) : prise en charge ({@code de} absent) ou transfert. Publié dans la
 * transaction de l'écriture ; {@code audit} le journalise de façon synchrone, et s'il échoue rien n'est écrit. Types neutres.
 */
public record SuiviTransfere(LocataireId locataire, Acteur auteur, UUID patient, Optional<Acteur> de, Acteur vers, Instant le)
        implements EvenementDomaine {

    public SuiviTransfere {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(de, "de");
        Objects.requireNonNull(vers, "vers");
        Objects.requireNonNull(le, "le");
    }
}
