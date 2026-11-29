package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Usager désigné par son identifiant interne (module patient), jamais par un identifiant (NAM, dossier). */
public record UsagerRef(UUID valeur) {

    public UsagerRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
