package ca.vinaitsolution.vinamedic.integration.domaine.service;

import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOru;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.champ;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.premiere;

/**
 * Analyse d'un ORU (ST-01 bis, règle 3) : PID, PV1-19 facultatif, puis un groupe par OBR (OBR-3.1, OBR-7, OBR-25, spécimen
 * SPM-4.1 ou, à défaut, OBR-15.1) avec ses OBX codées. Les segments avant le premier OBR (ORC, NTE…) sont ignorés.
 */
final class AnalyseurOru {

    static final int DEMANDES_MAXIMALES = 20;
    static final int OBSERVATIONS_MAXIMALES = 100;
    static final int LONGUEUR_IDENTIFIANT = 50;

    private AnalyseurOru() {
    }

    static MessageOru analyser(AnalyseurHl7.Entete entete, SegmentsHl7 segments) {
        String[] pid = segments.exiger("PID");
        Optional<String> visite = segments.premier("PV1").map(pv1 -> premiere(pv1, 19)).filter(numero -> !numero.isEmpty());
        List<List<String[]>> groupes = groupes(segments.tous());
        if (groupes.isEmpty() || groupes.size() > DEMANDES_MAXIMALES) {
            throw AnalyseurHl7.illisible();
        }
        return new MessageOru(entete.evenement(), entete.controle(), AnalyseurHl7.patient(pid), visite,
                groupes.stream().map(AnalyseurOru::demande).toList());
    }

    private static List<List<String[]>> groupes(List<String[]> segments) {
        List<List<String[]>> groupes = new ArrayList<>();
        for (String[] segment : segments) {
            if ("OBR".equals(segment[0])) {
                groupes.add(new ArrayList<>());
            }
            if (!groupes.isEmpty()) {
                groupes.getLast().add(segment);
            }
        }
        return groupes;
    }

    private static MessageOru.Demande demande(List<String[]> groupe) {
        String[] obr = groupe.getFirst();
        String identifiant = premiere(obr, 3);
        String statut = champ(obr, 25);
        String specimen = groupe.stream().filter(segment -> "SPM".equals(segment[0])).findFirst()
                .map(spm -> premiere(spm, 4)).filter(code -> !code.isEmpty()).orElseGet(() -> premiere(obr, 15));
        List<MessageOru.Observation> observations = groupe.stream().filter(segment -> "OBX".equals(segment[0]))
                .map(obx -> new MessageOru.Observation(premiere(obx, 3), premiere(obx, 5)))
                .filter(observation -> !observation.code().isEmpty() && !observation.valeur().isEmpty()).toList();
        boolean estIncomplet = identifiant.isEmpty() || identifiant.length() > LONGUEUR_IDENTIFIANT
                || statut.isEmpty() || specimen.isEmpty() || observations.size() > OBSERVATIONS_MAXIMALES;
        if (estIncomplet) {
            throw AnalyseurHl7.illisible();
        }
        return new MessageOru.Demande(identifiant, statut, AnalyseurHl7.horodatage(champ(obr, 7)), specimen, observations);
    }
}
