package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Saisie du pharmacien pour un usager d'une liste (EF-09) : retrait et annotation. */
public record SaisieEntree(boolean estRetiree, Optional<Annotation> annotation) {

    public SaisieEntree {
        Objects.requireNonNull(annotation, "annotation");
    }
}
