package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Conversions d'unités du tenant, lues dans les deux sens (sens inverse : 1 ÷ facteur, 34 chiffres significatifs,
 * DECIMAL128). Même unité → quantité inchangée ; aucune autre conversion n'est déduite (ni transitivité, ni facteur du logiciel) : sinon, non convertible.
 */
public record TableConversions(List<Conversion> conversions) {

    static final MathContext PRECISION = MathContext.DECIMAL128;

    public TableConversions {
        conversions = List.copyOf(conversions);
    }

    public static TableConversions vide() {
        return new TableConversions(List.of());
    }

    public Optional<BigDecimal> convertir(BigDecimal quantite, String de, String vers) {
        if (de.equals(vers)) {
            return Optional.of(quantite);
        }
        Optional<BigDecimal> directe = conversions.stream().filter(c -> c.source().equals(de) && c.cible().equals(vers))
                .findFirst().map(c -> quantite.multiply(c.facteur()));
        if (directe.isPresent()) {
            return directe;
        }
        return conversions.stream().filter(c -> c.source().equals(vers) && c.cible().equals(de)).findFirst()
                .map(c -> quantite.divide(c.facteur(), PRECISION));
    }

    /** Une conversion du tenant : quantité cible = quantité source × facteur. */
    public record Conversion(String source, String cible, BigDecimal facteur) {

        public Conversion {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(cible, "cible");
            Objects.requireNonNull(facteur, "facteur");
        }
    }
}
