package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant technique d'une ligne de l'historique des administrations (ajout seul). */
public record AdministrationId(UUID valeur) {

    public AdministrationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
