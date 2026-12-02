package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** Point complet d'une corrélation : la mesure de consommation et la mesure comparée, d'un même niveau et d'une même période. */
public record PointCorrelation(double x, double y) {

    /**
     * Points à décalage d'une période (VM-16b, ADR 0059) pour un niveau : la consommation de la période précédente et la mesure de la
     * période courante, quand les deux sont calculables. Les deux séries sont alignées sur les périodes du rapport (vide : niveau
     * absent ou mesure non calculable à cette période).
     */
    public static List<PointCorrelation> decales(List<Optional<Double>> consommations, List<Optional<Double>> mesures) {
        if (consommations.size() != mesures.size()) {
            throw new IllegalArgumentException("Séries de longueurs différentes");
        }
        return IntStream.range(1, mesures.size())
                .filter(periode -> consommations.get(periode - 1).isPresent() && mesures.get(periode).isPresent())
                .mapToObj(periode -> new PointCorrelation(consommations.get(periode - 1).orElseThrow(), mesures.get(periode).orElseThrow()))
                .toList();
    }
}
