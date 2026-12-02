package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Nature d'un résultat (VM-08, ADR 0049 ; VM-16b, ADR 0059) : culture si le code de l'analyse demandée (OBR-4.1) se traduit dans
 * le catalogue que le tenant désigne pour {@code laboratoire.analyses-culture} ; un OBR enfant (antibiogramme en groupe distinct)
 * garde l'identifiant chez la source de son résultat parent et n'est jamais une culture à part entière. Les <b>événements</b> sont
 * les analyses d'événement (ex. toxine de <i>C. difficile</i>, catalogue désigné pour {@code laboratoire.analyses-evenement}) dont
 * le résultat est positif : un résultat sans culture compte ainsi comme événement. Au plus {@value #EVENEMENTS_MAXIMAUX}, sans doublon.
 */
public record Classement(boolean estCulture, Optional<String> identifiantParent, List<ValeurRef> evenements) {

    public static final int EVENEMENTS_MAXIMAUX = 20;

    /** Ni culture, ni enfant, ni événement : un résultat que la ligne du temps ne montre que par ses mesures suivies. */
    public static final Classement AUCUN = new Classement(false, Optional.empty());

    public Classement {
        Objects.requireNonNull(identifiantParent, "identifiantParent");
        evenements = List.copyOf(new LinkedHashSet<>(evenements));
        if (evenements.size() > EVENEMENTS_MAXIMAUX) {
            throw new IllegalArgumentException("Trop d'événements pour une version");
        }
    }

    /** Classement sans événement. */
    public Classement(boolean estCulture, Optional<String> identifiantParent) {
        this(estCulture, identifiantParent, List.of());
    }

    /** Culture à part entière : désignée comme culture et sans résultat parent. */
    public boolean estCultureAPartEntiere() {
        return estCulture && identifiantParent.isEmpty();
    }
}
