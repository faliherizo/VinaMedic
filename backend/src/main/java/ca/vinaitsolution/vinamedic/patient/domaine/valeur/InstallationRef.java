package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Référence logique vers une installation du module organisation (vérification d'existence livrée avec MT-03). */
public record InstallationRef(UUID valeur) {

    public InstallationRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
