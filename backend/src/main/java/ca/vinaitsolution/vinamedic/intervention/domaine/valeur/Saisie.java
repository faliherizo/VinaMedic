package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Ce qui se consigne : type (catalogue), recommandation, résultat éventuel déjà connu (catalogue). */
public record Saisie(CodeValeur type, Texte recommandation, Optional<CodeValeur> resultat) {

    public Saisie {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(recommandation, "recommandation");
        Objects.requireNonNull(resultat, "resultat");
    }
}
