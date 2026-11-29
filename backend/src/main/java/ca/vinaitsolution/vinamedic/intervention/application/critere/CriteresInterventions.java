package ca.vinaitsolution.vinamedic.intervention.application.critere;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Filtres de la liste : usager, code de type, code de résultat, en attente seulement (aucun résultat) ; tous facultatifs. */
public record CriteresInterventions(Optional<UUID> patient, Optional<String> type, Optional<String> resultat, boolean estEnAttente) {

    public static final CriteresInterventions AUCUN = new CriteresInterventions(Optional.empty(), Optional.empty(), Optional.empty(),
            false);

    public CriteresInterventions {
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resultat, "resultat");
    }
}
