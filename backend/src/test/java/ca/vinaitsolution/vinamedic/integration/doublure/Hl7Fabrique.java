package ca.vinaitsolution.vinamedic.integration.doublure;

import java.util.Arrays;

/**
 * Messages ADT HL7 v2 de test, champ par champ. Valeurs fictives : aucun renseignement réel. Par défaut, un A01 complet :
 * dossier « MR » et provincial « JHN », unité URG, admission (PV1-44) et événement (EVN-2) au 2026-11-02 08:30.
 */
public record Hl7Fabrique(String evenement, String controle, String unite, String identifiants, String naissance,
                          String visite, String emetteur) {

    public static final String MOMENT = "202611020830";
    private static final int PV1_UNITE = 3;
    private static final int PV1_VISITE = 19;
    private static final int PV1_ADMISSION = 44;
    private static final int PV1_SORTIE = 45;

    public static Hl7Fabrique adt(String evenement, String controle) {
        return new Hl7Fabrique(evenement, controle, "URG", "H-123^^^HULL^MR~TREJ85041299^^^RAMQ^JHN", "19850412", "V-1001",
                "CLINIBASE|HULL");
    }

    public Hl7Fabrique unite(String code) {
        return new Hl7Fabrique(evenement, controle, code, identifiants, naissance, visite, emetteur);
    }

    public Hl7Fabrique identifiants(String pid3) {
        return new Hl7Fabrique(evenement, controle, unite, pid3, naissance, visite, emetteur);
    }

    public Hl7Fabrique naissance(String pid7) {
        return new Hl7Fabrique(evenement, controle, unite, identifiants, pid7, visite, emetteur);
    }

    public Hl7Fabrique visite(String pv119) {
        return new Hl7Fabrique(evenement, controle, unite, identifiants, naissance, pv119, emetteur);
    }

    /** MSH-3 et MSH-4 du système émetteur (VM-20 : eClinibase, Med-Urge, Stat-Urgence), « application|établissement ». */
    public Hl7Fabrique emetteur(String application) {
        return new Hl7Fabrique(evenement, controle, unite, identifiants, naissance, visite, application);
    }

    public String texte(String moment) {
        return String.join("\r", entete(), "EVN|" + evenement + "|" + moment,
                "PID|1||" + identifiants + "||Tremblay^Jeanne||" + naissance + "|F", pv1(moment, moment));
    }

    public String texte() {
        return texte(MOMENT);
    }

    public String entete() {
        return "MSH|^~\\&|" + emetteur + "|VinaMedic|SQO|20261102083000||ADT^" + evenement + "|" + controle + "|P|2.5";
    }

    public String pv1(String admission, String sortie) {
        String[] champs = new String[PV1_SORTIE + 1];
        Arrays.fill(champs, "");
        champs[0] = "PV1";
        champs[1] = "1";
        champs[2] = "I";
        champs[PV1_UNITE] = unite.isEmpty() ? "" : unite + "^^^HULL";
        champs[PV1_VISITE] = visite;
        champs[PV1_ADMISSION] = admission;
        champs[PV1_SORTIE] = sortie;
        return String.join("|", champs);
    }
}
