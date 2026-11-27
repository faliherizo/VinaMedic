package ca.vinaitsolution.vinamedic.integration.doublure;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Messages ORU^R01 HL7 v2 de test, champ par champ ; valeurs fictives. Par défaut : patient H-123 (MR) / TREJ85041299 (JHN),
 * sans PV1, un résultat L-1 final d'hémoculture « BC » prélevée le 2026-11-02 à 07:00, organisme « MRSA » (LOINC 11475-1).
 */
public record OruFabrique(String evenement, String controle, String visite, List<String> groupes) {

    public static final String PRELEVEMENT = "202611020700";
    public static final String OBSERVATION_ORGANISME = "11475-1";
    private static final int OBR_IDENTIFIANT = 3;
    private static final int OBR_PRELEVEMENT = 7;
    private static final int OBR_SPECIMEN = 15;
    private static final int OBR_STATUT = 25;

    public static OruFabrique oru(String controle) {
        return new OruFabrique("R01", controle, "", List.of(groupe("L-1", "F", "BC", "MRSA")));
    }

    /** Groupe OBR avec le spécimen en OBR-15 et une OBX d'organisme par code transmis. */
    public static String groupe(String identifiant, String statut, String specimen, String... organismes) {
        return String.join("\r", obr(identifiant, statut, specimen, PRELEVEMENT), observations(organismes));
    }

    /** Groupe OBR v2.5 : spécimen en SPM-4, OBR-15 vide. */
    public static String groupeSpm(String identifiant, String specimen, String... organismes) {
        return String.join("\r", obr(identifiant, "F", "", PRELEVEMENT), "SPM|1|||" + specimen + "^Spécimen^L",
                observations(organismes));
    }

    public static String obr(String identifiant, String statut, String specimen, String prelevement) {
        String[] champs = new String[OBR_STATUT + 1];
        Arrays.fill(champs, "");
        champs[0] = "OBR";
        champs[1] = "1";
        champs[OBR_IDENTIFIANT] = identifiant.isEmpty() ? "" : identifiant + "^SIL";
        champs[4] = "600-7^Culture sanguine^LN";
        champs[OBR_PRELEVEMENT] = prelevement;
        champs[OBR_SPECIMEN] = specimen;
        champs[OBR_STATUT] = statut;
        return String.join("|", champs);
    }

    private static String observations(String... organismes) {
        return IntStream.range(0, organismes.length).mapToObj(rang -> "OBX|" + (rang + 1) + "|CWE|" + OBSERVATION_ORGANISME
                + "^Microorganisme^LN||" + organismes[rang] + "^Organisme^L||||||F").collect(Collectors.joining("\r"));
    }

    public OruFabrique visite(String pv119) {
        return new OruFabrique(evenement, controle, pv119, groupes);
    }

    public OruFabrique groupes(String... remplacants) {
        return new OruFabrique(evenement, controle, visite, List.of(remplacants));
    }

    public OruFabrique evenement(String autre) {
        return new OruFabrique(autre, controle, visite, groupes);
    }

    public String texte() {
        String pv1 = visite.isEmpty() ? "" : "\rPV1|1|I|URG^^^HULL" + "|".repeat(16) + visite;
        return String.join("\r", "MSH|^~\\&|SIL|HULL|VinaMedic|SQO|20261102130000||ORU^" + evenement + "|" + controle + "|P|2.5",
                "PID|1||H-123^^^HULL^MR~TREJ85041299^^^RAMQ^JHN||Tremblay^Jeanne||19850412|F") + pv1 + "\rORC|RE"
                + "\r" + String.join("\r", groupes);
    }
}
