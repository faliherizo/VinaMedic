package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Critères d'un rapport : type, filtres combinés et regroupement choisi parmi ceux du type. */
public record CriteresRapport(TypeRapport type, FiltresRapport filtres, Optional<String> regroupement) {

    public CriteresRapport {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(filtres, "filtres");
        Objects.requireNonNull(regroupement, "regroupement");
    }
}
