package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Conformité d'une règle d'antibioprophylaxie sur une période (EF-28, surveillance qualitative) : chirurgies conformes, non
 * conformes et sans objet ; le taux de conformité porte sur les chirurgies jugées (conformes et non conformes) seulement.
 */
public record BilanConformite(int conformes, int nonConformes, int sansObjet) {

    public static final BilanConformite VIDE = new BilanConformite(0, 0, 0);
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public BilanConformite {
        if (conformes < 0 || nonConformes < 0 || sansObjet < 0) {
            throw new IllegalArgumentException("Un compte n'est jamais négatif");
        }
    }

    public BilanConformite avec(Conformite conformite) {
        return switch (conformite) {
            case CONFORME -> new BilanConformite(conformes + 1, nonConformes, sansObjet);
            case NON_CONFORME -> new BilanConformite(conformes, nonConformes + 1, sansObjet);
            case SANS_OBJET -> new BilanConformite(conformes, nonConformes, sansObjet + 1);
        };
    }

    public int jugees() {
        return conformes + nonConformes;
    }

    /** Pourcentage de chirurgies conformes parmi les jugées, au dixième (demi vers le haut) ; absent sans chirurgie jugée. */
    public Optional<BigDecimal> taux() {
        if (jugees() == 0) {
            return Optional.empty();
        }
        return Optional.of(BigDecimal.valueOf(conformes).multiply(CENT).divide(BigDecimal.valueOf(jugees()), 1, RoundingMode.HALF_UP));
    }
}
