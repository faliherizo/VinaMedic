package ca.vinaitsolution.vinamedic.decision.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Une alerte vient d'être émise ({@code CREEE}) ou est redevenue nouvelle ({@code REARMEE}) (VM-10), pour {@code suivi} (VM-09) et
 * {@code intervention} (VM-12). Types neutres seulement (UUID, texte, instant) : ni motif détaillé ni renseignement d'identité.
 */
public record AlerteEmise(LocataireId locataire, UUID alerte, UUID patient, UUID regle, String strategie, String nature,
                          String prioriteCode, int prioriteRang, String raison, Instant le) implements EvenementDomaine {

    public static final String CREEE = "CREEE";
    public static final String REARMEE = "REARMEE";

    public AlerteEmise {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(alerte, "alerte");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(regle, "regle");
        Objects.requireNonNull(raison, "raison");
        Objects.requireNonNull(le, "le");
    }
}
