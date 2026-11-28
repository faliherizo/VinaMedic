package ca.vinaitsolution.vinamedic.integration.domaine.service;

import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOru;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.champ;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.composantes;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.premiere;

/**
 * Analyse d'un ORU (ST-01 bis, règle 3 ; VM-05) : PID, PV1-19 facultatif, puis un groupe par OBR (OBR-3.1, OBR-7, OBR-25, spécimen
 * SPM-4.1 ou, à défaut, OBR-15.1) avec ses OBX codées. Les segments avant le premier OBR (ORC, NTE…) sont ignorés. Un OBR enfant
 * (OBR-29 renseigné) reste un groupe à part entière, comme avant VM-05 ; il porte en plus la référence de son parent (OBR-29) et de
 * l'isolat parent (OBR-26.2 et OBR-26.3), que lit la microbiologie.
 */
final class AnalyseurOru {

    static final int DEMANDES_MAXIMALES = 20;
    /** Observations à valeur par groupe : borne de ST-01 bis, inchangée. */
    static final int OBSERVATIONS_MAXIMALES = 100;
    /**
     * Toutes observations retenues par groupe, dont celles qui n'ont qu'une interprétation (VM-05) : au plus autant que de lignes
     * d'un antibiogramme ({@code VersionAntibiogramme.SENSIBILITES_MAXIMALES}), pour borner la mémoire sans changer ST-01 bis.
     */
    static final int OBSERVATIONS_RETENUES_MAXIMALES = 200;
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
                .map(AnalyseurOru::observation).filter(observation -> !observation.code().isEmpty()
                        && !(observation.valeur().isEmpty() && observation.detail().interpretation().isEmpty())).toList();
        long valuees = observations.stream().filter(observation -> !observation.valeur().isEmpty()).count();
        boolean estIncomplet = identifiant.isEmpty() || identifiant.length() > LONGUEUR_IDENTIFIANT
                || statut.isEmpty() || specimen.isEmpty() || valuees > OBSERVATIONS_MAXIMALES
                || observations.size() > OBSERVATIONS_RETENUES_MAXIMALES;
        if (estIncomplet) {
            throw AnalyseurHl7.illisible();
        }
        return new MessageOru.Demande(identifiant, statut, AnalyseurHl7.horodatage(champ(obr, 7)), specimen, observations,
                parent(obr), premiere(obr, 4));
    }

    /**
     * Parent d'un OBR enfant : résultat parent (OBR-29.2, 1re sous-composante, sinon OBR-29.1), isolat (OBR-26.2) et code de
     * l'organisme (OBR-26.3, 1re sous-composante) ; vide sans OBR-29.
     */
    private static Optional<MessageOru.Parent> parent(String[] obr) {
        String[] parent = composantes(champ(obr, 29));
        String filler = parent.length > 1 ? parent[1].split("&", -1)[0] : "";
        String identifiant = filler.isEmpty() ? parent[0].split("&", -1)[0] : filler;
        if (identifiant.isEmpty()) {
            return Optional.empty();
        }
        String[] resultat = composantes(champ(obr, 26));
        return Optional.of(new MessageOru.Parent(identifiant, resultat.length > 1 ? resultat[1] : "",
                resultat.length > 2 ? resultat[2].split("&", -1)[0] : ""));
    }

    /** OBX-3.1, OBX-5 (comparateur et nombre pour un type SN, sinon 1re composante), OBX-4, OBX-6.1, OBX-8 (1re répétition), OBX-17.1. */
    private static MessageOru.Observation observation(String[] obx) {
        String[] valeur = composantes(champ(obx, 5));
        String texte = "SN".equals(champ(obx, 2)) && valeur.length > 1 ? valeur[0] + valeur[1] : valeur[0];
        String interpretation = composantes(champ(obx, 8).split("~", -1)[0])[0];
        return new MessageOru.Observation(premiere(obx, 3), texte, new MessageOru.Detail(champ(obx, 4), premiere(obx, 6),
                interpretation, premiere(obx, 17)));
    }
}
