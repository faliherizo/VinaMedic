package ca.vinaitsolution.vinamedic.integration.domaine.service;

import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOru;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.champ;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.composantes;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.premiere;

/**
 * Analyse d'un ORU (ST-01 bis, règle 3 ; VM-05) : PID, PV1-19 facultatif, puis un groupe par OBR (OBR-3.1, OBR-7, OBR-25, spécimen
 * SPM-4.1 ou, à défaut, OBR-15.1) avec ses OBX codées. Les segments avant le premier OBR (ORC, NTE…) sont ignorés. Un OBR enfant
 * (OBR-29 renseigné : antibiogramme en groupe distinct) rattache ses OBX au groupe parent du même message ; une OBX sans OBX-4 y
 * prend le sous-identifiant de l'isolat parent (OBR-26.2). Parent absent du message : illisible.
 */
final class AnalyseurOru {

    static final int DEMANDES_MAXIMALES = 20;
    static final int OBSERVATIONS_MAXIMALES = 200;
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
        List<String[]> courant = null;
        String isolat = "";
        for (String[] segment : segments) {
            if ("OBR".equals(segment[0])) {
                Optional<String> parent = parent(segment);
                courant = parent.isPresent() ? groupeParent(groupes, parent.get()) : nouveauGroupe(groupes, segment);
                isolat = parent.isPresent() ? isolatParent(segment) : "";
            } else if (courant != null) {
                courant.add("OBX".equals(segment[0]) ? isole(segment, isolat) : segment);
            }
        }
        return groupes;
    }

    private static List<String[]> nouveauGroupe(List<List<String[]>> groupes, String[] obr) {
        List<String[]> groupe = new ArrayList<>();
        groupe.add(obr);
        groupes.add(groupe);
        return groupe;
    }

    /** Identifiant du résultat parent d'un OBR enfant (OBR-29.2, 1re sous-composante, sinon OBR-29.1), s'il en a un. */
    private static Optional<String> parent(String[] obr) {
        String[] parent = composantes(champ(obr, 29));
        String filler = parent.length > 1 ? parent[1].split("&", -1)[0] : "";
        String identifiant = filler.isEmpty() ? parent[0].split("&", -1)[0] : filler;
        return identifiant.isEmpty() ? Optional.empty() : Optional.of(identifiant);
    }

    /** Groupe déjà lu dont l'OBR-3.1 est l'identifiant du parent ; absent du message : illisible. */
    private static List<String[]> groupeParent(List<List<String[]>> groupes, String identifiant) {
        return groupes.stream().filter(groupe -> identifiant.equals(premiere(groupe.getFirst(), 3))).findFirst()
                .orElseThrow(AnalyseurHl7::illisible);
    }

    /** Sous-identifiant de l'isolat parent (OBR-26.2) ; texte vide si absent. */
    private static String isolatParent(String[] obr) {
        String[] resultatParent = composantes(champ(obr, 26));
        return resultatParent.length > 1 ? resultatParent[1] : "";
    }

    /** OBX d'un OBR enfant : sans OBX-4, elle prend le sous-identifiant de l'isolat parent. */
    private static String[] isole(String[] obx, String isolat) {
        if (!champ(obx, 4).isEmpty() || isolat.isEmpty()) {
            return obx;
        }
        String[] copie = Arrays.copyOf(obx, Math.max(obx.length, 5));
        Arrays.setAll(copie, indice -> copie[indice] == null ? "" : copie[indice]);
        copie[4] = isolat;
        return copie;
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
        boolean estIncomplet = identifiant.isEmpty() || identifiant.length() > LONGUEUR_IDENTIFIANT
                || statut.isEmpty() || specimen.isEmpty() || observations.size() > OBSERVATIONS_MAXIMALES;
        if (estIncomplet) {
            throw AnalyseurHl7.illisible();
        }
        return new MessageOru.Demande(identifiant, statut, AnalyseurHl7.horodatage(champ(obr, 7)), specimen, observations);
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
