package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un lot de migration (ST-10). */
public record LotMigrationId(UUID valeur) {

    public LotMigrationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
