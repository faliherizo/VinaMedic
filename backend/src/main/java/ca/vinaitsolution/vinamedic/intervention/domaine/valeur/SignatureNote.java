package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Signature d'une version de note (EF-15) : version signée, signataire ré-authentifié, instant et scellé. */
public record SignatureNote(int version, Acteur signataire, Instant le, Scelle scelle) {

    public SignatureNote {
        if (version < 1) {
            throw new IllegalArgumentException("Version signée invalide");
        }
        Objects.requireNonNull(signataire, "signataire");
        Objects.requireNonNull(le, "le");
        Objects.requireNonNull(scelle, "scelle");
    }
}
