package ca.vinaitsolution.vinamedic.integration.domaine.service;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Découpage HL7 v2 commun aux analyseurs : segments séparés par CR ou LF (dans l'ordre du message), champs « | »,
 * composantes « ^ ». MSH : le séparateur est le champ 1, donc l'indice i du découpage vaut MSH-(i+1) ; ailleurs, il vaut le champ.
 */
final class SegmentsHl7 {

    private final List<String[]> segments;

    private SegmentsHl7(List<String[]> segments) {
        this.segments = segments;
    }

    static SegmentsHl7 decouper(String brut) {
        return new SegmentsHl7(Arrays.stream((brut == null ? "" : brut).split("[\\r\\n]+"))
                .filter(ligne -> ligne.length() >= 3).map(ligne -> ligne.split("\\|", -1)).toList());
    }

    /** Le premier segment de ce nom, s'il existe. */
    Optional<String[]> premier(String nom) {
        return segments.stream().filter(segment -> nom.equals(segment[0])).findFirst();
    }

    String[] exiger(String nom) {
        return premier(nom).orElseThrow(AnalyseurHl7::illisible);
    }

    List<String[]> tous() {
        return segments;
    }

    static String champ(String[] champs, int indice) {
        return indice < champs.length ? champs[indice] : "";
    }

    static String[] composantes(String champ) {
        return champ.split("\\^", -1);
    }

    /** Première composante d'un champ. */
    static String premiere(String[] champs, int indice) {
        return composantes(champ(champs, indice))[0];
    }
}
