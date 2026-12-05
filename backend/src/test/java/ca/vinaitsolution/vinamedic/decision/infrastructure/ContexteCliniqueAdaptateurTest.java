package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.MesureSuivie;
import ca.vinaitsolution.vinamedic.decision.doublure.ChirurgiesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.decision.infrastructure.clinique.adaptateur.ContexteCliniqueAdaptateur;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammePublieVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreIsolatsVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PeriodePrelevementVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPublieeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ConsommationJourVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contexte clinique par les ports publiés (ADR 0048) : seules les dernières pages d'administrations comptent, seules les molécules
 * sous surveillance le jour de l'évaluation sont retenues (EF-24), les antibiogrammes sont réduits à antibiotique → interprétation.
 */
class ContexteCliniqueAdaptateurTest {

    private static final int PAGES = 25;
    private static final MesureSuivie CREATININE = new MesureSuivie("CREAT", new BigDecimal("131"), "µmol/L",
            AUJOURDHUI.atTime(7, 30));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final List<Integer> pagesLues = new ArrayList<>();
    private final List<PeriodePrelevementVue> periodes = new ArrayList<>();

    /** Administrations : une par page, VANCO (non surveillée) sur la dernière page, MERO ailleurs. */
    private final AdministrationsPatient administrations = new AdministrationsPatient() {
        @Override
        public Page<AdministrationPublieeVue> enVigueur(LocataireId tenant, String patientId, PeriodeAdministrationsVue periode,
                                                        Pagination pagination) {
            pagesLues.add(pagination.page());
            String code = pagination.page() == PAGES ? "AUTRE" : "MERO";
            return new Page<>(List.of(new AdministrationPublieeVue(UUID.randomUUID(), Optional.empty(), code, BigDecimal.TEN, "G",
                    "IV", periode.au().atStartOfDay(), periode.au(), Optional.empty())), pagination.page(), 1, PAGES);
        }

        @Override
        public Page<ConsommationJourVue> parJour(LocataireId tenant, String patientId, PeriodeAdministrationsVue periode,
                                                  Pagination pagination) {
            throw new UnsupportedOperationException();
        }
    };

    private final ChirurgiesMemoire actes = new ChirurgiesMemoire();

    private final HistoriqueAntibiogrammes historique = new HistoriqueAntibiogrammes() {
        @Override
        public List<AntibiogrammePublieVue> duPatient(LocataireId tenant, String patientId, PeriodePrelevementVue periode, int limite) {
            periodes.add(periode);
            return List.of(new AntibiogrammePublieVue(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), Optional.empty(),
                    UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "FINAL", 1, AUJOURDHUI.atStartOfDay(), List.of(
                    new AntibiogrammeVue.SensibiliteVue("CEFTRI", "S", Optional.empty(), Optional.empty(), Optional.of("CMI")),
                    new AntibiogrammeVue.SensibiliteVue("CEFTRI", "R", Optional.empty(), Optional.empty(), Optional.of("DISQUE")))));
        }

        @Override
        public List<AntibiogrammePublieVue> isolatsTestes(LocataireId tenant, PerimetreIsolatsVue perimetre, int limite) {
            throw new UnsupportedOperationException();
        }
    };

    @Test
    void doitRetenirLesDernieresPagesEtLesSeulesMoleculesSurveillees() {
        // Arrange
        Chirurgie opere = ProphylaxieFabrique.chirurgie(locataire, patient);
        actes.ajouter(opere);
        ContexteCliniqueAdaptateur adaptateur = new ContexteCliniqueAdaptateur(new ContexteCliniqueAdaptateur.Pharmacie(administrations,
                new VoisinsDecision()), historique, actes, (tenant, usager, jour) -> List.of(CREATININE));

        // Act
        ContexteUsager contexte = adaptateur.contexte(locataire, patient, AUJOURDHUI);

        // Assert
        assertThat(pagesLues).first().isEqualTo(1);
        assertThat(pagesLues.subList(1, pagesLues.size())).containsExactlyElementsOf(java.util.stream.IntStream
                .rangeClosed(PAGES - 19, PAGES).boxed().toList());
        assertThat(contexte.actes()).containsExactly(opere.acte());
        assertThat(contexte.mesures()).containsExactly(CREATININE);
        assertThat(contexte.prises()).hasSize(19).allSatisfy(prise -> {
            assertThat(prise.molecule()).isEqualTo("MERO");
            assertThat(prise.codeAtc()).isEqualTo("J01DH02");
        });
        assertThat(contexte.prises()).extracting(Prise::quantite).containsOnly(BigDecimal.TEN);
        assertThat(contexte.antibiogrammes()).singleElement().satisfies(antibiogramme ->
                assertThat(antibiogramme.estSensibleA("CEFTRI")).isTrue());
        assertThat(periodes).singleElement().satisfies(periode -> {
            assertThat(periode.debut()).isEqualTo(AUJOURDHUI.minusDays(90).atStartOfDay());
            assertThat(periode.fin()).isEqualTo(AUJOURDHUI.plusDays(1).atStartOfDay());
        });
    }

    @Test
    void doitLireToutesLesPagesQuandIlYEnAPeu() {
        // Arrange
        AdministrationsPatient unePage = new AdministrationsPatient() {
            @Override
            public Page<AdministrationPublieeVue> enVigueur(LocataireId tenant, String patientId, PeriodeAdministrationsVue periode,
                                                            Pagination pagination) {
                return new Page<>(List.of(new AdministrationPublieeVue(UUID.randomUUID(), Optional.empty(), "MERO", BigDecimal.ONE,
                        "G", "IV", periode.au().atStartOfDay(), periode.au(), Optional.empty())), 1, 100, 1);
            }

            @Override
            public Page<ConsommationJourVue> parJour(LocataireId tenant, String patientId, PeriodeAdministrationsVue periode,
                                                      Pagination pagination) {
                throw new UnsupportedOperationException();
            }
        };

        // Act
        ContexteUsager contexte = new ContexteCliniqueAdaptateur(new ContexteCliniqueAdaptateur.Pharmacie(unePage, new VoisinsDecision()),
                historique, actes, (tenant, usager, jour) -> List.of()).contexte(locataire, patient, AUJOURDHUI);

        // Assert
        assertThat(contexte.prises()).hasSize(1);
    }
}
