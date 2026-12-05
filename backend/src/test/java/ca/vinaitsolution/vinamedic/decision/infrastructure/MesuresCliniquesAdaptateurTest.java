package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.MesureSuivie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.infrastructure.clinique.adaptateur.MesuresCliniquesAdaptateur;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Mesures suivies du dépistage (VM-17) par les ports publiés : analyse traduite en son code du catalogue désigné, valeurs non
 * numériques et analyses hors catalogue écartées, fenêtre de {@value ca.vinaitsolution.vinamedic.decision.application.port.MesuresCliniques#FENETRE_JOURS}
 * jours dans le fuseau de la plateforme ; rien sans catalogue désigné.
 */
class MesuresCliniquesAdaptateurTest {

    private static final LocalDate JOUR = LocalDate.parse("2026-12-05");
    private static final ZoneId FUSEAU = ZoneId.of("America/Toronto");
    private static final UUID CATALOGUE = UUID.randomUUID();
    private static final UUID CREATININE = UUID.randomUUID();
    private static final UUID CRP = UUID.randomUUID();

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final List<PeriodeResultatsVue> periodes = new ArrayList<>();

    private final ResultatsPatient resultats = new ResultatsPatient() {
        @Override
        public List<CulturePublieeVue> cultures(LocataireId tenant, String patientId, PeriodeResultatsVue periode, int limite) {
            return List.of();
        }

        @Override
        public List<MesurePublieeVue> mesures(LocataireId tenant, String patientId, PeriodeResultatsVue periode, int limite) {
            periodes.add(periode);
            LocalDateTime le = JOUR.atTime(7, 30);
            return List.of(new MesurePublieeVue(UUID.randomUUID(), CREATININE, "131", new BigDecimal("131"), Optional.of("µmol/L"), "FINAL", le),
                    new MesurePublieeVue(UUID.randomUUID(), CRP, "<5", null, Optional.of("mg/L"), "FINAL", le),
                    new MesurePublieeVue(UUID.randomUUID(), UUID.randomUUID(), "9", new BigDecimal("9"), Optional.empty(), "FINAL", le),
                    new MesurePublieeVue(UUID.randomUUID(), CRP, "12", new BigDecimal("12"), Optional.empty(), "FINAL", le));
        }
    };

    private final ValeursCatalogue valeurs = new ValeursCatalogue() {
        @Override
        public List<CatalogueVue> catalogues(LocataireId tenant) {
            return List.of();
        }

        @Override
        public Optional<CatalogueVue> catalogue(LocataireId tenant, String catalogueId) {
            return Optional.empty();
        }

        @Override
        public List<ValeurCatalogueVue> valeurs(LocataireId tenant, String catalogueId) {
            return List.of(valeur(CREATININE, "CREAT"), valeur(CRP, "CRP"));
        }

        @Override
        public Optional<ValeurCatalogueVue> resoudre(LocataireId tenant, String catalogueId, String systemeSource, String codeSource) {
            return Optional.empty();
        }
    };

    private static ValeurCatalogueVue valeur(UUID id, String code) {
        return new ValeurCatalogueVue(id, CATALOGUE, code, Map.of("fr-CA", code), 1, LocalDate.parse("2020-01-01"), Optional.empty(),
                true, false);
    }

    @Test
    void doitTraduireLAnalyseEnCodeEtEcarterLesValeursNonNumeriquesOuHorsCatalogue() {
        // Arrange
        MesuresCliniquesAdaptateur adaptateur = new MesuresCliniquesAdaptateur(resultats, (tenant, role) -> Optional.of(CATALOGUE),
                valeurs, FUSEAU);

        // Act
        List<MesureSuivie> mesures = adaptateur.recentes(locataire, patient, JOUR);

        // Assert
        assertThat(mesures).containsExactly(new MesureSuivie("CREAT", new BigDecimal("131"), "µmol/L", JOUR.atTime(7, 30)),
                new MesureSuivie("CRP", new BigDecimal("12"), "", JOUR.atTime(7, 30)));
        assertThat(periodes).containsExactly(new PeriodeResultatsVue(JOUR.minusDays(30).atStartOfDay(), JOUR.plusDays(1).atStartOfDay(),
                JOUR.minusDays(30).atStartOfDay(FUSEAU).toInstant(), JOUR.plusDays(1).atStartOfDay(FUSEAU).toInstant()));
    }

    @Test
    void doitNeRienLireSansCatalogueDesigne() {
        // Arrange
        MesuresCliniquesAdaptateur adaptateur = new MesuresCliniquesAdaptateur(resultats, (tenant, role) -> Optional.empty(), valeurs,
                FUSEAU);

        // Act
        List<MesureSuivie> mesures = adaptateur.recentes(locataire, patient, JOUR);

        // Assert
        assertThat(mesures).isEmpty();
        assertThat(periodes).isEmpty();
    }
}
