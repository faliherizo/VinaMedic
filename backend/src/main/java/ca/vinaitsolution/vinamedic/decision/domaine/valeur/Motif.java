package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.Map;
import java.util.Objects;

/**
 * Raison d'un constat : code stable que le client traduit et arguments nommés (molécule, jours, seuil…) ; aucune phrase n'est
 * composée par le serveur (aucune chaîne de traduction en dur) ni aucun renseignement d'identité de l'usager.
 */
public record Motif(String code, Map<String, String> arguments) {

    public Motif {
        Objects.requireNonNull(code, "code");
        arguments = Map.copyOf(arguments);
    }
}
