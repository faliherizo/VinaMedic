package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Contenu utile d'un message ADT HL7 v2 (ST-01) ; jamais conservé tel quel (ENF-021). Les valeurs d'identifiant ne figurent dans
 * aucun {@code toString()}.
 */
public record MessageAdt(String evenement, String controle, PatientTransmis patient, Visite visite) implements MessageHl7 {

    public MessageAdt {
        Objects.requireNonNull(evenement, "evenement");
        Objects.requireNonNull(controle, "controle");
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(visite, "visite");
    }

    /** Visite (PV1) : numéro, unité éventuelle (PV1-3.1), moment de l'événement, contexte clinique (ST-16 a). */
    public record Visite(String numero, Optional<String> unite, LocalDateTime moment, ContexteCliniqueTransmis contexte) {

        public Visite {
            Objects.requireNonNull(contexte, "contexte");
        }

        /** Visite sans contexte clinique. */
        public Visite(String numero, Optional<String> unite, LocalDateTime moment) {
            this(numero, unite, moment, ContexteCliniqueTransmis.VIDE);
        }
    }
}
