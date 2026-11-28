package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.AntibiogrammeId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Antibiogrammes de test, valeurs fictives : culture prélevée le 2026-11-02 à 07:00, reçue le même jour à 13:00. */
public final class AntibiogrammeFabrique {

    public static final LocalDateTime PRELEVEMENT = LocalDateTime.parse("2026-11-02T07:00");
    public static final Instant RECU_LE = Instant.parse("2026-11-02T18:00:00Z");
    public static final UUID ORGANISME = UUID.fromString("0f000000-0000-4000-8000-0000000000a1");
    public static final UUID SPECIMEN = UUID.fromString("0f000000-0000-4000-8000-0000000000b1");
    public static final UUID INSTALLATION = UUID.fromString("0f000000-0000-4000-8000-0000000000c1");

    private AntibiogrammeFabrique() {
    }

    public static Sensibilite sensibilite(String antimicrobien, Interpretation interpretation) {
        return new Sensibilite(new CodeAntimicrobien(antimicrobien), interpretation, Optional.of(new ValeurMesuree("<=0.5")),
                Optional.of("mg/L"), Optional.of("CMI"));
    }

    public static VersionAntibiogramme.Constats constats(LocalDateTime preleveLe, Sensibilite... sensibilites) {
        return new VersionAntibiogramme.Constats(ORGANISME, SPECIMEN, Optional.empty(), preleveLe, List.of(sensibilites));
    }

    public static VersionAntibiogramme.Reception reception(StatutAntibiogramme statut, VersionAntibiogramme.Constats constats) {
        return new VersionAntibiogramme.Reception(statut, constats, RECU_LE);
    }

    /** Culture d'un usager : le résultat de laboratoire qui porte les isolats. */
    public record Culture(UUID patient, UUID resultat) {
    }

    /** Antibiogramme final de cet isolat de ce résultat (origine SIL-P / L-1), reçu à cet instant. */
    public static Antibiogramme isolat(LocataireId locataire, Culture culture, String isolat, Instant recuLe) {
        return Antibiogramme.recevoir(new AntibiogrammeId(UUID.randomUUID()), locataire, new Antibiogramme.Rattachement(
                        new PatientRef(culture.patient()), new ResultatRef(culture.resultat()),
                        new OrigineAntibiogramme("SIL-P", "L-" + culture.resultat()),
                        new NumeroIsolat(isolat), INSTALLATION),
                new VersionAntibiogramme.Reception(StatutAntibiogramme.FINAL, constats(PRELEVEMENT,
                        sensibilite("VANCO", Interpretation.S)), recuLe));
    }

    /** Antibiogramme préliminaire de l'isolat 1, une ligne PIP-TAZO sensible, prélevé à cet instant. */
    public static Antibiogramme antibiogramme(LocataireId locataire, UUID patient, LocalDateTime preleveLe) {
        return Antibiogramme.recevoir(new AntibiogrammeId(UUID.randomUUID()), locataire, new Antibiogramme.Rattachement(
                        new PatientRef(patient), new ResultatRef(UUID.randomUUID()), new OrigineAntibiogramme("SIL-P", "L-1"),
                        new NumeroIsolat("1"), INSTALLATION),
                reception(StatutAntibiogramme.PRELIMINAIRE, constats(preleveLe, sensibilite("PIP-TAZO", Interpretation.S))));
    }
}
