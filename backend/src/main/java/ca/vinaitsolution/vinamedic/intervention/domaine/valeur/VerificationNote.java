package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Résultat de la vérification d'une note (EF-15) : sa dernière signature est-elle intacte (empreinte recalculée identique, sceau
 * valide), altérée, ou la note n'a-t-elle jamais été signée ? La signature vérifiée nomme le signataire et l'instant.
 */
public record VerificationNote(Statut statut, Optional<SignatureNote> signature) {

    public enum Statut {
        INTACTE,
        ALTEREE,
        NON_SIGNEE
    }

    public VerificationNote {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(signature, "signature");
        if (signature.isEmpty() != (statut == Statut.NON_SIGNEE)) {
            throw new IllegalArgumentException("Signature et statut incohérents");
        }
    }
}
