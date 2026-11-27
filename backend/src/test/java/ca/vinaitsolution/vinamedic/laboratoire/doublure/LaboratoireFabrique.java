package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Résultats de test : hémoculture prélevée le 2026-11-02 à 07:00, un organisme, reçue à 13:00 UTC. */
public final class LaboratoireFabrique {

    public static final LocalDateTime PRELEVEMENT = LocalDateTime.parse("2026-11-02T07:00");
    public static final Instant RECEPTION = Instant.parse("2026-11-02T13:00:00Z");
    public static final ValeurRef HEMOCULTURE = new ValeurRef(UUID.fromString("00000000-0000-4000-8000-0000000000b1"));
    public static final ValeurRef SARM = new ValeurRef(UUID.fromString("00000000-0000-4000-8000-0000000000a1"));

    private LaboratoireFabrique() {
    }

    public static VersionResultat version(StatutResultat statut) {
        return new VersionResultat(statut, Optional.empty(), new VersionResultat.Constats(HEMOCULTURE, PRELEVEMENT,
                List.of(SARM)), RECEPTION);
    }

    public static VersionResultat versionAuSejour(StatutResultat statut, SejourRef sejour, Instant recuLe) {
        return new VersionResultat(statut, Optional.of(sejour), new VersionResultat.Constats(HEMOCULTURE, PRELEVEMENT,
                List.of(SARM, new ValeurRef(UUID.randomUUID()))), recuLe);
    }

    public static Resultat resultat(LocataireId locataire, PatientRef patient, String identifiant) {
        return Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire,
                new Resultat.Rattachement(patient, new OrigineResultat("SIL-P", identifiant)),
                version(StatutResultat.PRELIMINAIRE));
    }
}
