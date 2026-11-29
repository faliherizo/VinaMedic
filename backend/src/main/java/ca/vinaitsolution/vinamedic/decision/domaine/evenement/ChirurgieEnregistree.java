package ca.vinaitsolution.vinamedic.decision.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Un cas chirurgical vient d'être saisi ({@code SAISIE}) ou annulé ({@code ANNULEE}) (VM-11) : l'usager est réinscrit au
 * dépistage dans la même transaction. Types neutres seulement (UUID, date, texte, instant).
 */
public record ChirurgieEnregistree(LocataireId locataire, UUID chirurgie, UUID patient, LocalDate jourIncision, String raison,
                                   Instant le) implements EvenementDomaine {

    public static final String SAISIE = "SAISIE";
    public static final String ANNULEE = "ANNULEE";

    public ChirurgieEnregistree {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(chirurgie, "chirurgie");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(jourIncision, "jourIncision");
        Objects.requireNonNull(raison, "raison");
        Objects.requireNonNull(le, "le");
    }
}
