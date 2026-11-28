package ca.vinaitsolution.vinamedic.microbiologie.domaine.evenement;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Une version d'antibiogramme vient d'être ajoutée (VM-05), pour {@code decision} (VM-10). Types neutres seulement (UUID, texte,
 * date) : code de l'antimicrobien du référentiel et interprétation, jamais de code source ni de contenu de message.
 */
public record AntibiogrammeRecu(LocataireId locataire, UUID antibiogramme, UUID resultat, UUID patient, Optional<UUID> sejour,
                                UUID organisme, String statut, int version, LocalDateTime preleveLe,
                                List<Sensibilite> sensibilites) implements EvenementDomaine {

    /** Antimicrobien testé (code du référentiel) et interprétation ({@code S}, {@code I} ou {@code R}). */
    public record Sensibilite(String antimicrobien, String interpretation) {
    }

    public AntibiogrammeRecu {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(antibiogramme, "antibiogramme");
        Objects.requireNonNull(sejour, "sejour");
        sensibilites = List.copyOf(sensibilites);
    }
}
