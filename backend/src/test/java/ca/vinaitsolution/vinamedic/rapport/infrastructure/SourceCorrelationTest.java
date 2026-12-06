package ca.vinaitsolution.vinamedic.rapport.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConsommationAntimicrobiens;
import ca.vinaitsolution.vinamedic.consommation.application.vue.AntibiotiquesInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.IndicateursConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LigneConsommationVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.EvenementsLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ComptesEvenementsVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ResistancesCumulees;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.IsolatsOrganismeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ResistancePublieeVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.RapportTropVolumineux;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinamedic.rapport.doublure.ResistancesFixes;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur.SourceCorrelationAdaptateur;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Source des corrélations (VM-16, VM-16b, EF-27, ADR 0056, ADR 0059) sur ports publiés simulés : niveaux × périodes, % R regroupé
 * au seuil, incidence des événements (isolats et toxines sans culture), coefficients de Pearson immédiats et décalés, bornes.
 */
class SourceCorrelationTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final PeriodeRapport TROIS_MOIS = new PeriodeRapport(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-03-31"));
    private static final UUID NORD = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    private static final String C_DIFFICILE = "0e000000-0000-4000-8000-0000000000cd";

    private static final String TOXINE = "0e000000-0000-4000-8000-0000000000f1";
    private static final EvenementsLaboratoire AUCUN_EVENEMENT = (locataire, du, au, criteres) -> new ComptesEvenementsVue(List.of(), false);

    private final List<CriteresConsommationVue> criteresRecus = new ArrayList<>();
    private final List<EvenementsLaboratoire.Criteres> evenementsDemandes = new ArrayList<>();

    /** Laboratoire simulé : le même compte de toxines positives à chaque tranche, et les critères reçus. */
    private EvenementsLaboratoire toxines(ComptesEvenementsVue comptes) {
        return (locataire, du, au, criteres) -> {
            evenementsDemandes.add(criteres);
            return comptes;
        };
    }

    private static LigneConsommationVue ligne(UUID lieu, long joursPresence, String dot) {
        Optional<LieuConsommationVue> nomme = Optional.of(new LieuConsommationVue(lieu, Optional.of("7N"), Optional.of("Hôpital Nord")));
        return new LigneConsommationVue(nomme, nomme, Optional.empty(), Optional.empty(), Optional.empty(), joursPresence,
                new IndicateursConsommationVue(BigDecimal.ONE, 1, 1, Optional.empty(), Optional.ofNullable(dot).map(BigDecimal::new),
                        Optional.empty(), 1, 0), Optional.empty());
    }

    /** Consommation simulée : la ligne de chaque tranche, rang par rang (la dernière se répète). */
    private ConsommationAntimicrobiens consommation(Function<Integer, List<LigneConsommationVue>> parTranche) {
        return new ConsommationAntimicrobiens() {
            @Override
            public ConsommationVue calculer(LocataireId locataire, CriteresConsommationVue criteres) {
                criteresRecus.add(criteres);
                List<LigneConsommationVue> lignes = parTranche.apply(criteresRecus.size() - 1);
                return new ConsommationVue(criteres.du(), criteres.au(), criteres.axes(), 0, lignes.isEmpty() ? null
                        : lignes.getFirst().indicateurs(), lignes, List.of());
            }

            @Override
            public Optional<AntibiotiquesInfectionVue> autourDeLEpisode(LocataireId locataire, String patientId,
                                                                       FenetreInfectionVue fenetre) {
                return Optional.empty();
            }
        };
    }

    private static ResistancePublieeVue profil(int sensibles, int resistants, boolean estPublie) {
        return new ResistancePublieeVue(Map.of("fr-CA", "E. coli"), "CEFTRI", Map.of(), new ResistancePublieeVue.Comptes(sensibles, 0,
                resistants), estPublie ? Optional.of(BigDecimal.TEN) : Optional.empty());
    }

    private static SourceRapport.Execution execution(PeriodeRapport periode, Map<String, Set<String>> filtres, String regroupement) {
        return new SourceRapport.Execution(new CriteresRapport(TypeRapport.CORRELATION, new FiltresRapport(filtres),
                Optional.ofNullable(regroupement)), periode, "fr-CA");
    }

    @Test
    void doitMesurerChaqueNiveauDeChaqueMoisEtCorrelerLesPointsComplets() {
        // Arrange
        List<String> dots = List.of("10", "20", "30");
        List<Integer> resistants = new ArrayList<>(List.of(1, 2, 3));
        ResistancesFixes resistances = new ResistancesFixes(filtres -> List.of(profil(10 - resistants.getFirst(), resistants.removeFirst(),
                true)), filtres -> List.of(new IsolatsOrganismeVue(C_DIFFICILE, Map.of(), 2)));
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> List.of(ligne(NORD, 1000, dots.get(rang)))),
                resistances, AUCUN_EVENEMENT);

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TROIS_MOIS, Map.of("evenements", Set.of(C_DIFFICILE),
                "classesAtc", Set.of("J01D")), "INSTALLATION_MOIS"));

        // Assert
        assertThat(tableau.colonnes()).extracting(TableauRapportVue.Colonne::code).containsExactly("niveau", "periode", "dotPour1000",
                "pourcentageResistant", "incidencePour10000", "joursPresence");
        assertThat(tableau.lignes()).containsExactly(List.of("Hôpital Nord", "2026-01", "10.00", "10.00", "20.00", "1000"),
                List.of("Hôpital Nord", "2026-02", "20.00", "20.00", "20.00", "1000"),
                List.of("Hôpital Nord", "2026-03", "30.00", "30.00", "20.00", "1000"));
        assertThat(tableau.syntheses()).containsExactly(new TableauRapportVue.Synthese("consommation-resistance", Optional.of("1.00"), 3),
                new TableauRapportVue.Synthese("consommation-evenements", Optional.empty(), 3),
                new TableauRapportVue.Synthese("consommation-resistance-decalee", Optional.empty(), 2),
                new TableauRapportVue.Synthese("consommation-evenements-decalee", Optional.empty(), 2));
        assertThat(criteresRecus).extracting(CriteresConsommationVue::axes).containsOnly(List.of("INSTALLATION"));
        assertThat(criteresRecus.getFirst().classesAtc()).containsExactly("J01D");
        assertThat(resistances.appels()).filteredOn(ResistancesFixes.Appel::estIsolats).first().satisfies(appel -> {
            assertThat(appel.filtres().organismes()).containsExactly(C_DIFFICILE);
            assertThat(appel.filtres().perimetre().installations()).containsExactly(NORD.toString());
        });
    }

    @Test
    void doitTenirPourNonCalculableUnPourcentageSousLeSeuilEtSansIsolatTeste() {
        // Arrange
        List<List<ResistancePublieeVue>> reponses = new ArrayList<>(List.of(List.of(profil(20, 5, true), profil(1, 1, false)), List.of()));
        ResistancesFixes resistances = new ResistancesFixes(filtres -> reponses.removeFirst(), filtres -> List.of());
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> List.of(ligne(NORD, 500, null))),
                resistances, AUCUN_EVENEMENT);

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(new PeriodeRapport(LocalDate.parse("2026-01-01"),
                LocalDate.parse("2026-06-30")), Map.of(), "UNITE_TRIMESTRE"));

        // Assert
        assertThat(tableau.lignes()).extracting(ligne -> ligne.subList(1, 5)).containsExactly(List.of("2026-T1", "", "", ""),
                List.of("2026-T2", "", "", ""));
        assertThat(resistances.appels()).noneMatch(ResistancesFixes.Appel::estIsolats).first()
                .satisfies(appel -> assertThat(appel.filtres().perimetre().unites()).containsExactly(NORD.toString()));
        assertThat(tableau.syntheses()).extracting(TableauRapportVue.Synthese::points).containsExactly(0, 0, 0, 0);
    }

    @Test
    void doitIgnorerLesLignesSansLieuNiJoursPresenceEtRegrouperParInstallationEtTrimestreParDefaut() {
        // Arrange
        LigneConsommationVue sansLieu = new LigneConsommationVue(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), 100, ligne(NORD, 1, "1").indicateurs(), Optional.empty());
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> List.of(sansLieu, ligne(NORD, 0, "1"),
                ligne(NORD, 10, "2"))), new ResistancesFixes(filtres -> List.of(), filtres -> List.of()), AUCUN_EVENEMENT);

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TROIS_MOIS, Map.of(), null));

        // Assert
        assertThat(tableau.lignes()).singleElement().satisfies(ligne -> assertThat(ligne.get(1)).isEqualTo("2026-T1"));
        assertThat(source.regroupements().getFirst()).isEqualTo("INSTALLATION_TRIMESTRE");
        assertThat(source.filtres()).contains("evenements", "organismes", "unites");
        assertThat(source.type()).isEqualTo(TypeRapport.CORRELATION);
    }

    @Test
    void doitRefuserPlusDeDouzePeriodes() {
        // Arrange
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> List.of()),
                new ResistancesFixes(filtres -> List.of(), filtres -> List.of()), AUCUN_EVENEMENT);
        SourceRapport.Execution treizeMois = execution(new PeriodeRapport(LocalDate.parse("2026-01-15"), LocalDate.parse("2027-01-14")),
                Map.of(), "UNITE_MOIS");

        // Act & Assert
        assertThatThrownBy(() -> source.produire(LOCATAIRE, treizeMois)).isInstanceOf(RapportTropVolumineux.class);
    }

    @Test
    void doitRefuserPlusDeDixNiveaux() {
        // Arrange
        List<LigneConsommationVue> onze = IntStream.range(0, 11).mapToObj(rang -> ligne(UUID.randomUUID(), 10, "1")).toList();
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> onze),
                new ResistancesFixes(filtres -> List.of(), filtres -> List.of()), AUCUN_EVENEMENT);
        SourceRapport.Execution execution = execution(TROIS_MOIS, Map.of(), null);

        // Act & Assert
        assertThatThrownBy(() -> source.produire(LOCATAIRE, execution)).isInstanceOf(RapportTropVolumineux.class);
    }

    @Test
    void doitRegrouperLesResistantsDeToutesLesCasesPubliees() {
        // Arrange
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> List.of(ligne(NORD, 10, "1"))),
                new ResistancesFixes(filtres -> List.of(profil(8, 2, true), profil(5, 5, true)), filtres -> List.of()), AUCUN_EVENEMENT);

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TROIS_MOIS, Map.of(), null));

        // Assert
        assertThat(tableau.lignes().getFirst().get(3)).isEqualTo("35.00");
        assertThat(ResistancesCumulees.Perimetre.TOUT.unites()).isEmpty();
    }

    @Test
    void doitAjouterAuxIsolatsLesToxinesPositivesSansCultureDuNiveau() {
        // Arrange
        ComptesEvenementsVue comptes = new ComptesEvenementsVue(List.of(new ComptesEvenementsVue.Compte(TOXINE, 3)), false);
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> List.of(ligne(NORD, 1000, "10"))),
                new ResistancesFixes(filtres -> List.of(), filtres -> List.of(new IsolatsOrganismeVue(C_DIFFICILE, Map.of(), 2))),
                toxines(comptes));

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TROIS_MOIS, Map.of("evenements", Set.of(C_DIFFICILE, TOXINE)),
                "UNITE_TRIMESTRE"));

        // Assert
        assertThat(tableau.lignes().getFirst().get(4)).isEqualTo("50.00");
        assertThat(evenementsDemandes).singleElement().satisfies(criteres -> {
            assertThat(criteres.analyses()).containsExactlyInAnyOrder(C_DIFFICILE, TOXINE);
            assertThat(criteres.unites()).containsExactly(NORD.toString());
            assertThat(criteres.installations()).isEmpty();
        });
    }

    @Test
    void doitRefuserLeRapportQuandLesEvenementsDuLaboratoireDepassentLeurBorne() {
        // Arrange
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> List.of(ligne(NORD, 1000, "10"))),
                new ResistancesFixes(filtres -> List.of(), filtres -> List.of()), toxines(ComptesEvenementsVue.DEPASSE));
        SourceRapport.Execution execution = execution(TROIS_MOIS, Map.of("evenements", Set.of(TOXINE)), null);

        // Act & Assert
        assertThatThrownBy(() -> source.produire(LOCATAIRE, execution)).isInstanceOf(RapportTropVolumineux.class);
    }

    @Test
    void doitCorrelerLaConsommationDeLaPeriodePrecedenteALaResistanceDeLaPeriodeCourante() {
        // Arrange
        List<String> dots = List.of("10", "20", "30", "40");
        List<Integer> resistants = new ArrayList<>(List.of(9, 2, 4, 6));
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> List.of(ligne(NORD, 1000, dots.get(rang)))),
                new ResistancesFixes(filtres -> List.of(profil(10 - resistants.getFirst(), resistants.removeFirst(), true)),
                        filtres -> List.of()), AUCUN_EVENEMENT);

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(new PeriodeRapport(LocalDate.parse("2026-01-01"),
                LocalDate.parse("2026-04-30")), Map.of(), "INSTALLATION_MOIS"));

        // Assert
        assertThat(tableau.syntheses()).filteredOn(synthese -> synthese.code().equals("consommation-resistance-decalee")).singleElement()
                .isEqualTo(new TableauRapportVue.Synthese("consommation-resistance-decalee", Optional.of("1.00"), 3));
    }

    @Test
    void doitNeFormerAucunPointDecaleQuandLeNiveauManqueALaPeriodePrecedente() {
        // Arrange
        SourceCorrelationAdaptateur source = new SourceCorrelationAdaptateur(consommation(rang -> rang == 1 ? List.of()
                : List.of(ligne(NORD, 1000, "10"))), new ResistancesFixes(filtres -> List.of(profil(8, 2, true)), filtres -> List.of()),
                AUCUN_EVENEMENT);

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TROIS_MOIS, Map.of(), "INSTALLATION_MOIS"));

        // Assert
        assertThat(tableau.lignes()).hasSize(2);
        assertThat(tableau.syntheses()).filteredOn(synthese -> synthese.code().endsWith("decalee"))
                .extracting(TableauRapportVue.Synthese::points).containsExactly(0, 0);
    }
}
