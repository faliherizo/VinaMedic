package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Rapport de réconciliation d'un lot (ST-10, règle 3) : messages lus, traités, sans effet, doublons et rejetés, rejets par cause.
 * Immuable : chaque message compté rend un nouveau bilan.
 */
public record BilanLot(int traites, int sansEffet, int doublons, int rejetes, Map<String, RejetsCause> causes) {

    public static final BilanLot VIDE = new BilanLot(0, 0, 0, 0, Map.of());
    private static final BigDecimal CENT = BigDecimal.valueOf(100);
    private static final int DECIMALES = 2;

    public BilanLot {
        causes = Map.copyOf(causes);
    }

    public int lus() {
        return traites + sansEffet + doublons + rejetes;
    }

    /** Taux de rejet en pour cent, au centième ; 0 pour un lot sans message. */
    public BigDecimal tauxRejet() {
        return lus() == 0 ? BigDecimal.ZERO.setScale(DECIMALES)
                : BigDecimal.valueOf(rejetes).multiply(CENT).divide(BigDecimal.valueOf(lus()), DECIMALES, RoundingMode.HALF_UP);
    }

    /** Bilan après un message de plus ; un rejet porte sa cause (code stable) et son identifiant de contrôle. */
    public BilanLot compter(IssueMessageLot issue, Optional<String> cause, String controle) {
        return switch (issue) {
            case TRAITE -> new BilanLot(traites + 1, sansEffet, doublons, rejetes, causes);
            case SANS_EFFET -> new BilanLot(traites, sansEffet + 1, doublons, rejetes, causes);
            case DOUBLON -> new BilanLot(traites, sansEffet, doublons + 1, rejetes, causes);
            case REJETE -> rejeter(cause.orElse("integration.lot.cause-inconnue"), controle);
        };
    }

    private BilanLot rejeter(String cause, String controle) {
        Map<String, RejetsCause> suite = new TreeMap<>(causes);
        suite.merge(cause, new RejetsCause(0, List.of()).plus(controle), (avant, nouveau) -> avant.plus(controle));
        return new BilanLot(traites, sansEffet, doublons, rejetes + 1, suite);
    }
}
