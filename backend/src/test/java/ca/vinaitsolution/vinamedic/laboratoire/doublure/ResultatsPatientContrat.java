package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.HistoriqueTropVolumineux;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Mesure;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat du port publié de la ligne du temps (VM-08, CA-1, CA-3, CA-4), exécuté contre la doublure en mémoire et contre
 * l'adaptateur PostgreSQL : cultures et mesures de la version courante, période {@code [debut, fin[}, tenant et usager exacts,
 * limite explicite (LSP).
 */
public interface ResultatsPatientContrat {

    LocalDateTime PRELEVEMENT = LocalDateTime.parse("2026-11-03T08:15");
    PeriodeResultatsVue NOVEMBRE = new PeriodeResultatsVue(LocalDateTime.parse("2026-11-01T00:00"),
            LocalDateTime.parse("2026-12-01T00:00"));
    ValeurRef CRP = new ValeurRef(UUID.fromString("5e080000-0000-4000-8000-0000000000f1"));
    ValeurRef CREATININE = new ValeurRef(UUID.fromString("5e080000-0000-4000-8000-0000000000f2"));

    ResultatRepository resultats();

    ResultatsPatient port();

    @Test
    default void doitRendreLaCultureAvecSesVersionsPreliminairePuisFinale() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Resultat culture = recevoir(locataire, patient, PRELEVEMENT, List.of());
        culture.reviser(patient, version(StatutResultat.FINAL, PRELEVEMENT, List.of(), "2026-11-05T15:00:00Z"));
        resultats().mettreAJour(culture);

        // Act
        List<CulturePublieeVue> cultures = port().cultures(locataire, patient.valeur().toString(), NOVEMBRE, 10);

        // Assert
        assertThat(cultures).singleElement().satisfies(vue -> {
            assertThat(vue.resultat()).isEqualTo(culture.id().valeur());
            assertThat(vue.typeSpecimen()).isEqualTo(LaboratoireFabrique.HEMOCULTURE.valeur());
            assertThat(vue.preleveLe()).isEqualTo(PRELEVEMENT);
            assertThat(vue.versions()).extracting(CulturePublieeVue.Version::numero, CulturePublieeVue.Version::statut,
                    CulturePublieeVue.Version::recuLe, CulturePublieeVue.Version::organismes).containsExactly(
                    tuple(1, "PRELIMINAIRE", Instant.parse("2026-11-04T13:00:00Z"), List.of(LaboratoireFabrique.SARM.valeur())),
                    tuple(2, "FINAL", Instant.parse("2026-11-05T15:00:00Z"), List.of(LaboratoireFabrique.SARM.valeur())));
        });
        assertThat(port().mesures(locataire, patient.valeur().toString(), NOVEMBRE, 10)).isEmpty();
    }

    @Test
    default void doitRendreLesMesuresDeLaVersionCouranteEtLesTenirHorsDesCultures() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Resultat biochimie = recevoir(locataire, patient, PRELEVEMENT, List.of(new Mesure(CRP, new ValeurMesuree("<5"),
                Optional.of("mg/L")), new Mesure(CREATININE, new ValeurMesuree("88.5"), Optional.empty())));

        // Act
        List<MesurePublieeVue> mesures = port().mesures(locataire, patient.valeur().toString(), NOVEMBRE, 10);

        // Assert
        assertThat(mesures).extracting(MesurePublieeVue::resultat, MesurePublieeVue::analyse, MesurePublieeVue::valeur,
                MesurePublieeVue::unite, MesurePublieeVue::statut, MesurePublieeVue::preleveLe).containsExactly(
                tuple(biochimie.id().valeur(), CRP.valeur(), "<5", Optional.of("mg/L"), "PRELIMINAIRE", PRELEVEMENT),
                tuple(biochimie.id().valeur(), CREATININE.valeur(), "88.5", Optional.empty(), "PRELIMINAIRE", PRELEVEMENT));
        assertThat(mesures).extracting(MesurePublieeVue::nombre).usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("5"), new BigDecimal("88.5"));
        assertThat(port().cultures(locataire, patient.valeur().toString(), NOVEMBRE, 10)).isEmpty();
    }

    @Test
    default void doitRelireLesMesuresConserveesDansLaVersion() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Resultat resultat = recevoir(locataire, patient, PRELEVEMENT, List.of(new Mesure(CRP, new ValeurMesuree(">=200"),
                Optional.of("mg/L"))));

        // Act
        Optional<Resultat> relu = resultats().parOrigine(locataire, resultat.rattachement().origine());

        // Assert
        assertThat(relu).hasValueSatisfying(lu -> assertThat(lu.courante().constats().mesures()).containsExactly(
                new Mesure(CRP, new ValeurMesuree(">=200"), Optional.of("mg/L"))));
    }

    @Test
    default void doitBornerLaPeriodeAuDebutInclusEtALaFinExclue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Resultat premier = recevoir(locataire, patient, NOVEMBRE.debut(), List.of());
        recevoir(locataire, patient, NOVEMBRE.fin(), List.of());
        recevoir(locataire, patient, NOVEMBRE.debut().minusMinutes(1), List.of());

        // Act
        List<CulturePublieeVue> cultures = port().cultures(locataire, patient.valeur().toString(), NOVEMBRE, 10);

        // Assert
        assertThat(cultures).extracting(CulturePublieeVue::resultat).containsExactly(premier.id().valeur());
    }

    @Test
    default void doitTaireLesResultatsDUnAutreTenantDUnAutreUsagerOuDUnUsagerMalForme() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        recevoir(locataire, patient, PRELEVEMENT, List.of(new Mesure(CRP, new ValeurMesuree("12"), Optional.empty())));
        recevoir(locataire, patient, PRELEVEMENT, List.of());

        // Act
        List<CulturePublieeVue> autreTenant = port().cultures(new LocataireId(UUID.randomUUID()), patient.valeur().toString(),
                NOVEMBRE, 10);

        // Assert
        assertThat(autreTenant).isEmpty();
        assertThat(port().mesures(new LocataireId(UUID.randomUUID()), patient.valeur().toString(), NOVEMBRE, 10)).isEmpty();
        assertThat(port().cultures(locataire, UUID.randomUUID().toString(), NOVEMBRE, 10)).isEmpty();
        assertThat(port().mesures(locataire, "pas-un-uuid", NOVEMBRE, 10)).isEmpty();
        assertThat(port().cultures(locataire, null, NOVEMBRE, 10)).isEmpty();
    }

    @Test
    default void doitRefuserExplicitementUnDepassementDeLaLimite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        recevoir(locataire, patient, PRELEVEMENT, List.of());
        recevoir(locataire, patient, PRELEVEMENT.plusHours(1), List.of());

        // Act & Assert
        assertThatExceptionOfType(HistoriqueTropVolumineux.class)
                .isThrownBy(() -> port().cultures(locataire, patient.valeur().toString(), NOVEMBRE, 1))
                .satisfies(erreur -> assertThat(erreur.code()).isEqualTo("laboratoire.historique.limite-depassee"));
    }

    @Test
    default void doitRefuserExplicitementTropDeMesures() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        recevoir(locataire, patient, PRELEVEMENT, List.of(new Mesure(CRP, new ValeurMesuree("1"), Optional.empty()),
                new Mesure(CREATININE, new ValeurMesuree("2"), Optional.empty())));

        // Act & Assert
        assertThatExceptionOfType(HistoriqueTropVolumineux.class)
                .isThrownBy(() -> port().mesures(locataire, patient.valeur().toString(), NOVEMBRE, 0));
    }

    private Resultat recevoir(LocataireId locataire, PatientRef patient, LocalDateTime prelevement, List<Mesure> mesures) {
        Resultat resultat = Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire, new Resultat.Rattachement(patient,
                new OrigineResultat("SIL-P", "L-" + UUID.randomUUID())), version(StatutResultat.PRELIMINAIRE, prelevement, mesures,
                "2026-11-04T13:00:00Z"));
        resultats().ajouter(resultat);
        return resultat;
    }

    private static VersionResultat version(StatutResultat statut, LocalDateTime prelevement, List<Mesure> mesures, String recuLe) {
        return new VersionResultat(statut, Optional.empty(), new VersionResultat.Constats(LaboratoireFabrique.HEMOCULTURE,
                prelevement, List.of(LaboratoireFabrique.SARM), mesures), Instant.parse(recuLe));
    }
}
