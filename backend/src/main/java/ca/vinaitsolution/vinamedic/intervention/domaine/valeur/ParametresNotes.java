package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Paramètres des notes du tenant (EF-16) : type d'identifiant dont la valeur est imprimée comme numéro d'assurance maladie (NAM).
 * Vide : la note s'imprime sans NAM, ce que le PDF signale.
 */
public record ParametresNotes(Optional<UUID> typeAssuranceMaladie) {

    public static final ParametresNotes AUCUN = new ParametresNotes(Optional.empty());

    public ParametresNotes {
        Objects.requireNonNull(typeAssuranceMaladie, "typeAssuranceMaladie");
    }
}
