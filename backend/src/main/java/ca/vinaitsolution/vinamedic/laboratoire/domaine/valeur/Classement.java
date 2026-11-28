package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Nature d'un résultat pour la ligne du temps (VM-08, ADR 0049) : culture si le code de l'analyse demandée (OBR-4.1) se traduit dans
 * le catalogue que le tenant désigne pour {@code laboratoire.analyses-culture} ; un OBR enfant (antibiogramme en groupe distinct)
 * garde l'identifiant chez la source de son résultat parent et n'est jamais une culture à part entière.
 */
public record Classement(boolean estCulture, Optional<String> identifiantParent) {

    /** Ni culture ni enfant : un résultat que la ligne du temps ne montre que par ses mesures suivies. */
    public static final Classement AUCUN = new Classement(false, Optional.empty());

    public Classement {
        Objects.requireNonNull(identifiantParent, "identifiantParent");
    }

    /** Culture à part entière : désignée comme culture et sans résultat parent. */
    public boolean estCultureAPartEntiere() {
        return estCulture && identifiantParent.isEmpty();
    }
}
