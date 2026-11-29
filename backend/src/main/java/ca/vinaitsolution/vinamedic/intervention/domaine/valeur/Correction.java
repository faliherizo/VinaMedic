package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Correction motivée (ADR 0051) : motif obligatoire et valeurs corrigées (type, résultat, recommandation). */
public record Correction(Texte motif, Optional<CodeValeur> type, Optional<CodeValeur> resultat, Optional<Texte> recommandation) {

    public Correction {
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resultat, "resultat");
        Objects.requireNonNull(recommandation, "recommandation");
    }
}
