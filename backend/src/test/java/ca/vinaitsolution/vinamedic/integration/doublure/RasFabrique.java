package ca.vinaitsolution.vinamedic.integration.doublure;

import java.util.Arrays;

/**
 * Messages RAS^O17 HL7 v2.5.1 de référence de GespharX (VM-04), champ par champ. Valeurs fictives : aucun renseignement réel. Par
 * défaut : une dose de 4,5 g IV de GX-PIPTAZ45 administrée le 2026-11-27 à 08:00 (CP, ajout), ordre EXE-77 / ordonnance ORD-77,
 * toutes les 8 heures, usager identifié par son identifiant provincial « JHN », sans numéro de visite.
 */
public record RasFabrique(String controle, String medicament, String quantite, String statut, String action,
                          String identifiants, String visite) {

    public static final String ADMINISTREE_LE = "202611270800";
    private static final int RXA_STATUT = 20;
    private static final int RXA_ACTION = 21;
    private static final int PV1_VISITE = 19;

    public static RasFabrique ras(String controle) {
        return new RasFabrique(controle, "GX-PIPTAZ45", "4.5", "CP", "A", "TREJ85041299^^^RAMQ^JHN", "");
    }

    public RasFabrique medicament(String code) {
        return new RasFabrique(controle, code, quantite, statut, action, identifiants, visite);
    }

    public RasFabrique quantite(String valeur) {
        return new RasFabrique(controle, medicament, valeur, statut, action, identifiants, visite);
    }

    public RasFabrique statut(String rxa20) {
        return new RasFabrique(controle, medicament, quantite, rxa20, action, identifiants, visite);
    }

    public RasFabrique action(String rxa21) {
        return new RasFabrique(controle, medicament, quantite, statut, rxa21, identifiants, visite);
    }

    public RasFabrique identifiants(String pid3) {
        return new RasFabrique(controle, medicament, quantite, statut, action, pid3, visite);
    }

    public RasFabrique visite(String pv119) {
        return new RasFabrique(controle, medicament, quantite, statut, action, identifiants, pv119);
    }

    public String texte() {
        return String.join("\r", "MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||RAS^O17^RAS_O17|" + controle + "|P|2.5.1",
                "PID|1||" + identifiants + "||Tremblay^Jeanne||19850412", pv1(), "ORC|RE|ORD-77|EXE-77", "TQ1|1||Q8H",
                "RXE|^Q8H^^20261127|" + medicament + "^Antibiotique|" + quantite + "||g", rxa(), "RXR|IV");
    }

    private String pv1() {
        String[] champs = new String[PV1_VISITE + 1];
        Arrays.fill(champs, "");
        champs[0] = "PV1";
        champs[1] = "1";
        champs[2] = "I";
        champs[PV1_VISITE] = visite;
        return String.join("|", champs);
    }

    private String rxa() {
        String[] champs = new String[RXA_ACTION + 1];
        Arrays.fill(champs, "");
        champs[0] = "RXA";
        champs[1] = "0";
        champs[2] = "1";
        champs[3] = ADMINISTREE_LE;
        champs[4] = "202611270830";
        champs[5] = medicament + "^Antibiotique";
        champs[6] = quantite;
        champs[7] = "g";
        champs[RXA_STATUT] = statut;
        champs[RXA_ACTION] = action;
        return String.join("|", champs);
    }
}
