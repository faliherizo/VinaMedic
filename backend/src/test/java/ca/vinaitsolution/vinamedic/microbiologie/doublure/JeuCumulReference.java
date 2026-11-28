package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.AntibiogrammeId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PeriodeAnalyse;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Jeu de référence de l'antibiogramme cumulé (docs/stories/VM-14.md § 6), valeurs fictives, attendus calculés à la main : onze
 * isolats A1 à A11 (A11 dans un autre tenant), période 2026-01-01 → 2026-06-30.
 */
public final class JeuCumulReference {

    public static final PeriodeAnalyse SEMESTRE = new PeriodeAnalyse(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-06-30"));
    public static final UUID ECOLI = UUID.fromString("0e000000-0000-4000-8000-0000000000e1");
    public static final UUID SAUR = UUID.fromString("0e000000-0000-4000-8000-0000000000e2");
    public static final UUID URINE = UUID.fromString("0e000000-0000-4000-8000-0000000000f1");
    public static final UUID SANG = UUID.fromString("0e000000-0000-4000-8000-0000000000f2");
    /** Séjour de l'usager P1, dans lequel A1 et A2 sont prélevés. */
    public static final UUID SEJOUR_P1 = UUID.fromString("0e000000-0000-4000-8000-0000000000a1");
    public static final String CEFTRI = "CEFTRI";
    public static final String MERO = "MERO";
    public static final String VANCO = "VANCO";
    private static final Instant RECU = Instant.parse("2026-07-02T12:00:00Z");

    private JeuCumulReference() {
    }

    /** Ajoute le jeu par ces deux opérations (ajout d'un antibiogramme, de sa version suivante). */
    public static void enregistrer(LocataireId locataire, LocataireId autre, Consumer<Antibiogramme> ajouter,
                                   Consumer<Antibiogramme> ajouterVersion) {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        List<Antibiogramme> isolats = new ArrayList<>(List.of(
                finale(locataire, p1, new Prelevement(ECOLI, "2026-01-10", URINE, Optional.of(SEJOUR_P1)), ligne(CEFTRI, "R"), ligne(MERO, "S")),
                finale(locataire, p1, new Prelevement(ECOLI, "2026-03-02", URINE, Optional.of(SEJOUR_P1)), ligne(CEFTRI, "S"), ligne(MERO, "S")),
                finale(locataire, p2, new Prelevement(ECOLI, "2026-02-05", SANG, Optional.empty()), ligne(CEFTRI, "S", "CMI"),
                        ligne(CEFTRI, "I", "KB"), ligne(MERO, "S")),
                finale(locataire, UUID.randomUUID(), new Prelevement(ECOLI, "2026-04-12", URINE, Optional.empty()), ligne(CEFTRI, "S"),
                        ligne(MERO, "S")),
                finale(locataire, UUID.randomUUID(), new Prelevement(ECOLI, "2026-05-20", URINE, Optional.empty()), ligne(CEFTRI, "S")),
                recevoir(locataire, UUID.randomUUID(), StatutAntibiogramme.PRELIMINAIRE,
                        constats(new Prelevement(ECOLI, "2026-06-03", URINE, Optional.empty()), ligne(CEFTRI, "R"))),
                finale(locataire, p1, new Prelevement(SAUR, "2026-01-15", SANG, Optional.empty()), ligne(VANCO, "S")),
                finale(locataire, p2, new Prelevement(SAUR, "2026-07-01", SANG, Optional.empty()), ligne(VANCO, "R")),
                finale(autre, UUID.randomUUID(), new Prelevement(ECOLI, "2026-03-03", URINE, Optional.empty()), ligne(CEFTRI, "R"))));
        isolats.forEach(ajouter);
        Antibiogramme retire = finale(locataire, UUID.randomUUID(), new Prelevement(ECOLI, "2026-06-01", URINE, Optional.empty()), ligne(CEFTRI, "S"));
        ajouter.accept(retire);
        retire.retirer(RECU.plusSeconds(60));
        ajouterVersion.accept(retire);
        Antibiogramme corrige = finale(locataire, UUID.randomUUID(), new Prelevement(ECOLI, "2026-03-03", URINE, Optional.empty()), ligne(CEFTRI, "R"));
        ajouter.accept(corrige);
        corrige.reviser(new VersionAntibiogramme.Reception(StatutAntibiogramme.CORRIGE, constats(new Prelevement(ECOLI, "2026-03-03", URINE, Optional.empty()), ligne(CEFTRI, "S")), RECU.plusSeconds(120)));
        ajouterVersion.accept(corrige);
    }

    /** Organisme isolé, jour de prélèvement (07:00), type de spécimen et séjour facultatif. */
    private record Prelevement(UUID organisme, String jour, UUID specimen, Optional<UUID> sejour) {
    }

    private static Antibiogramme finale(LocataireId locataire, UUID patient, Prelevement prelevement, Sensibilite... lignes) {
        return recevoir(locataire, patient, StatutAntibiogramme.FINAL, constats(prelevement, lignes));
    }

    private static VersionAntibiogramme.Constats constats(Prelevement prelevement, Sensibilite... lignes) {
        return new VersionAntibiogramme.Constats(prelevement.organisme(), prelevement.specimen(), prelevement.sejour(),
                LocalDateTime.parse(prelevement.jour() + "T07:00"), List.of(lignes));
    }

    private static Antibiogramme recevoir(LocataireId locataire, UUID patient, StatutAntibiogramme statut,
                                          VersionAntibiogramme.Constats constats) {
        UUID resultat = UUID.randomUUID();
        return Antibiogramme.recevoir(new AntibiogrammeId(UUID.randomUUID()), locataire, new Antibiogramme.Rattachement(
                        new PatientRef(patient), new ResultatRef(resultat), new OrigineAntibiogramme("SIL-P", "C-" + resultat),
                        new NumeroIsolat("1"), AntibiogrammeFabrique.INSTALLATION),
                new VersionAntibiogramme.Reception(statut, constats, RECU));
    }

    private static Sensibilite ligne(String antimicrobien, String interpretation) {
        return ligne(antimicrobien, interpretation, "CMI");
    }

    private static Sensibilite ligne(String antimicrobien, String interpretation, String methode) {
        return new Sensibilite(new CodeAntimicrobien(antimicrobien), Interpretation.lire(interpretation), Optional.empty(),
                Optional.empty(), Optional.of(methode));
    }
}
