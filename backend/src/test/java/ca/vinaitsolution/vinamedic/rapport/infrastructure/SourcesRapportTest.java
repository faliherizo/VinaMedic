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
import ca.vinaitsolution.vinamedic.consommation.application.vue.MedecinConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.MoleculeConsommationVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.CompteAlertesVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CompteInterventionsVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ResistancesCumulees;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ResistancePublieeVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinamedic.rapport.doublure.ResistancesFixes;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.Cellules;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur.SourceAlertesAdaptateur;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur.SourceConsommationAdaptateur;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur.SourceInterventionsAdaptateur;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.source.adaptateur.SourceResistanceAdaptateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Sources des quatre types de rapport (VM-15, EF-07) sur ports publiés simulés : colonnes, libellés dans la langue, nombres neutres. */
class SourcesRapportTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final PeriodeRapport TRIMESTRE = new PeriodeRapport(LocalDate.parse("2026-04-01"), LocalDate.parse("2026-06-30"));
    private static final UUID UNITE = UUID.fromString("00000000-0000-4000-8000-0000000000a1");
    private static final IndicateursConsommationVue INDICATEURS = new IndicateursConsommationVue(new BigDecimal("12.345"), 7, 5,
            Optional.of(new BigDecimal("41.1666")), Optional.empty(), Optional.of(new BigDecimal("16.6667")), 9, 0);

    private final List<CriteresConsommationVue> criteresRecus = new ArrayList<>();

    private static SourceRapport.Execution execution(TypeRapport type, Map<String, Set<String>> filtres, Optional<String> regroupement,
                                                     String langue) {
        return new SourceRapport.Execution(new CriteresRapport(type, new FiltresRapport(filtres), regroupement), TRIMESTRE, langue);
    }

    private static ResourceBundleMessageSource messages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messages.setFallbackToSystemLocale(false);
        return messages;
    }

    private SourceConsommationAdaptateur consommation(LigneConsommationVue ligne) {
        return new SourceConsommationAdaptateur(new ConsommationAntimicrobiens() {
            @Override
            public ConsommationVue calculer(LocataireId locataire, CriteresConsommationVue criteres) {
                criteresRecus.add(criteres);
                return new ConsommationVue(criteres.du(), criteres.au(), criteres.axes(), 300, INDICATEURS, List.of(ligne), List.of());
            }

            @Override
            public Optional<AntibiotiquesInfectionVue> autourDeLEpisode(LocataireId locataire, String patientId,
                                                                       FenetreInfectionVue fenetre) {
                return Optional.empty();
            }
        });
    }

    private static LigneConsommationVue ligne(Optional<LieuConsommationVue> lieu, Optional<MoleculeConsommationVue> molecule,
                                              Optional<String> classeAtc) {
        return new LigneConsommationVue(lieu, lieu, molecule, classeAtc, Optional.empty(), 300, INDICATEURS, Optional.empty());
    }

    @Test
    void doitRendreLaConsommationParAntibiotiqueParDefautEnNombresNeutres() {
        // Arrange
        MoleculeConsommationVue amoxicilline = new MoleculeConsommationVue("J01CA04", Optional.empty(),
                Map.of("fr-CA", "Amoxicilline", "en-CA", "Amoxicillin"), Optional.of("J01CA"));
        SourceConsommationAdaptateur source = consommation(ligne(Optional.empty(), Optional.of(amoxicilline), Optional.empty()));

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.CONSOMMATION,
                Map.of("unites", Set.of(UNITE.toString()), "classesAtc", Set.of("J01C")), Optional.empty(), "en-CA"));

        // Assert
        assertThat(tableau.colonnes()).extracting(TableauRapportVue.Colonne::code).containsExactly("molecule", "ddd", "dot", "lot",
                "dddPour1000", "dotPour1000", "lotPour1000", "joursPresence");
        assertThat(tableau.lignes()).containsExactly(List.of("Amoxicillin", "12.35", "7", "5", "41.17", "", "16.67", "300"));
        assertThat(criteresRecus).singleElement().satisfies(criteres -> {
            assertThat(criteres.axes()).containsExactly("MOLECULE");
            assertThat(criteres.unites()).containsExactly(UNITE.toString());
            assertThat(criteres.classesAtc()).containsExactly("J01C");
            assertThat(criteres.du()).isEqualTo(TRIMESTRE.du());
        });
    }

    @ParameterizedTest
    @CsvSource({"CLASSE_ATC,classe_atc,J01CA", "UNITE,unite,7 Nord", "INSTALLATION,installation,7 Nord"})
    void doitRendreLaConsommationSelonLeRegroupementDemande(String regroupement, String colonne, String dimension) {
        // Arrange
        LieuConsommationVue lieu = new LieuConsommationVue(UNITE, Optional.of("7N"), Optional.of("7 Nord"));
        SourceConsommationAdaptateur source = consommation(ligne(Optional.of(lieu), Optional.empty(), Optional.of("J01CA")));

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.CONSOMMATION, Map.of(), Optional.of(regroupement),
                "fr-CA"));

        // Assert
        assertThat(tableau.colonnes().getFirst().code()).isEqualTo(colonne);
        assertThat(tableau.lignes().getFirst().getFirst()).isEqualTo(dimension);
    }

    @ParameterizedTest
    @CsvSource(value = {"Tremblay, Anne|Tremblay, Anne (1234567)", "|1234567"}, delimiter = '|')
    void doitRendreLaConsommationParMedecinSousSonNomEtSonIdentifiant(String nom, String dimension) {
        // Arrange
        MedecinConsommationVue medecin = new MedecinConsommationVue("1234567", Optional.ofNullable(nom));
        LigneConsommationVue ligne = new LigneConsommationVue(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), 300, INDICATEURS, Optional.of(medecin));
        SourceConsommationAdaptateur source = consommation(ligne);

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.CONSOMMATION,
                Map.of("medecins", Set.of("1234567")), Optional.of("MEDECIN"), "fr-CA"));

        // Assert
        assertThat(tableau.colonnes().getFirst().code()).isEqualTo("medecin");
        assertThat(tableau.lignes().getFirst().getFirst()).isEqualTo(dimension);
        assertThat(criteresRecus.getFirst().medecins()).containsExactly("1234567");
    }

    @ParameterizedTest
    @CsvSource({"MOLECULE,''", "CLASSE_ATC,''", "UNITE,''", "INSTALLATION,''"})
    void doitLaisserVideUneDimensionAbsente(String regroupement, String dimension) {
        // Arrange
        SourceConsommationAdaptateur source = consommation(ligne(Optional.empty(), Optional.empty(), Optional.empty()));

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.CONSOMMATION, Map.of(), Optional.of(regroupement),
                "fr-CA"));

        // Assert
        assertThat(tableau.lignes().getFirst().getFirst()).isEqualTo(dimension);
    }

    @Test
    void doitNommerUnLieuSansNomParSonCode() {
        // Arrange
        LieuConsommationVue lieu = new LieuConsommationVue(UNITE, Optional.of("7N"), Optional.empty());
        SourceConsommationAdaptateur source = consommation(ligne(Optional.of(lieu), Optional.empty(), Optional.empty()));

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.CONSOMMATION, Map.of(), Optional.of("UNITE"),
                "fr-CA"));

        // Assert
        assertThat(tableau.lignes().getFirst().getFirst()).isEqualTo("7N");
    }

    @Test
    void doitNommerUnLieuSansNomNiCodeParSonIdentifiant() {
        // Arrange
        LieuConsommationVue lieu = new LieuConsommationVue(UNITE, Optional.empty(), Optional.empty());
        SourceConsommationAdaptateur source = consommation(ligne(Optional.of(lieu), Optional.empty(), Optional.empty()));

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.CONSOMMATION, Map.of(), Optional.of("UNITE"),
                "fr-CA"));

        // Assert
        assertThat(tableau.lignes().getFirst().getFirst()).isEqualTo(UNITE.toString());
    }

    @Test
    void doitDeclarerLesFiltresEtRegroupementsDeLaConsommation() {
        // Arrange
        SourceConsommationAdaptateur source = consommation(ligne(Optional.empty(), Optional.empty(), Optional.empty()));

        // Act
        List<String> filtres = source.filtres();

        // Assert
        assertThat(filtres).containsExactly("installations", "unites", "molecules", "classesAtc", "medecins");
        assertThat(source.regroupements()).containsExactly("MOLECULE", "CLASSE_ATC", "UNITE", "INSTALLATION", "MEDECIN");
        assertThat(source.type()).isEqualTo(TypeRapport.CONSOMMATION);
    }

    @Test
    void doitTotaliserLesAlertesDeChaqueRegleParEtat() {
        // Arrange
        List<Set<String>> reglesDemandees = new ArrayList<>();
        SourceAlertesAdaptateur source = new SourceAlertesAdaptateur((locataire, du, au, regles) -> {
            reglesDemandees.add(regles);
            return List.of(new CompteAlertesVue("DUREE", Map.of("fr-CA", "Durée", "en-CA", "Duration"), "NOUVELLE", 2),
                    new CompteAlertesVue("DUREE", Map.of("fr-CA", "Durée", "en-CA", "Duration"), "TRAITEE", 3),
                    new CompteAlertesVue("DOSE", Map.of("fr-CA", "Dose"), "IMPERTINENTE", 1));
        });

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.ALERTES, Map.of("regles", Set.of("DUREE", "DOSE")),
                Optional.empty(), "en-CA"));

        // Assert
        assertThat(tableau.colonnes()).extracting(TableauRapportVue.Colonne::code).containsExactly("regle", "etat.NOUVELLE", "etat.VUE",
                "etat.REPORTEE", "etat.TRAITEE", "etat.IMPERTINENTE", "total");
        assertThat(tableau.lignes()).containsExactly(List.of("Duration", "2", "0", "0", "3", "0", "5"),
                List.of("Dose", "0", "0", "0", "0", "1", "1"));
        assertThat(reglesDemandees).containsExactly(Set.of("DUREE", "DOSE"));
        assertThat(source.filtres()).containsExactly("regles");
        assertThat(source.regroupements()).containsExactly("REGLE");
        assertThat(source.type()).isEqualTo(TypeRapport.ALERTES);
    }

    @ParameterizedTest
    @CsvSource({"fr-CA,Acceptée,En attente de réponse", "en-CA,Accepted,Awaiting response"})
    void doitCompterLesInterventionsParTypeEtResultatEnAttenteDansLaLangue(String langue, String accepteeLibelle, String enAttente) {
        // Arrange
        ValeurInterventionVue desescalade = new ValeurInterventionVue("DESESCALADE", Map.of("fr-CA", "Désescalade", "en-CA",
                "De-escalation"), true);
        ValeurInterventionVue acceptee = new ValeurInterventionVue("ACCEPTEE", Map.of("fr-CA", "Acceptée", "en-CA", "Accepted"), true);
        List<Set<String>> typesDemandes = new ArrayList<>();
        SourceInterventionsAdaptateur source = new SourceInterventionsAdaptateur((locataire, du, au, types) -> {
            typesDemandes.add(types);
            return List.of(new CompteInterventionsVue(desescalade, Optional.of(acceptee), 4),
                    new CompteInterventionsVue(desescalade, Optional.empty(), 2));
        }, messages());

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.INTERVENTIONS, Map.of("types", Set.of("DESESCALADE")),
                Optional.empty(), langue));

        // Assert
        assertThat(tableau.lignes()).extracting(ligne -> ligne.get(1)).containsExactly(accepteeLibelle, enAttente);
        assertThat(tableau.lignes()).extracting(ligne -> ligne.get(2)).containsExactly("4", "2");
        assertThat(typesDemandes).containsExactly(Set.of("DESESCALADE"));
    }

    @Test
    void doitDeclarerLeFiltreEtLeRegroupementDesInterventions() {
        // Arrange
        SourceInterventionsAdaptateur source = new SourceInterventionsAdaptateur((locataire, du, au, types) -> List.of(), messages());

        // Act
        List<String> filtres = source.filtres();

        // Assert
        assertThat(filtres).containsExactly("types");
        assertThat(source.regroupements()).containsExactly("TYPE_RESULTAT");
        assertThat(source.type()).isEqualTo(TypeRapport.INTERVENTIONS);
    }

    @Test
    void doitTrierLesProfilsDeResistanceParOrganismePuisAntimicrobien() {
        // Arrange
        List<ResistancesCumulees.Filtres> filtresRecus = new ArrayList<>();
        SourceResistanceAdaptateur source = new SourceResistanceAdaptateur(new ResistancesFixes(filtres -> {
            filtresRecus.add(filtres);
            return List.of(new ResistancePublieeVue(Map.of("fr-CA", "S. aureus"), "VANCO", Map.of("fr-CA", "Vancomycine"),
                            new ResistancePublieeVue.Comptes(1, 0, 0), Optional.empty()),
                    new ResistancePublieeVue(Map.of("fr-CA", "E. coli"), "MERO", Map.of(), new ResistancePublieeVue.Comptes(3, 0, 0),
                            Optional.of(new BigDecimal("100"))),
                    new ResistancePublieeVue(Map.of("fr-CA", "E. coli"), "CEFTRI", Map.of("fr-CA", "Ceftriaxone"),
                            new ResistancePublieeVue.Comptes(3, 1, 1), Optional.of(new BigDecimal("60"))));
        }, filtres -> List.of()));

        // Act
        TableauRapportVue tableau = source.produire(LOCATAIRE, execution(TypeRapport.RESISTANCE, Map.of("antimicrobiens", Set.of("MERO")),
                Optional.empty(), "fr-CA"));

        // Assert
        assertThat(tableau.lignes()).containsExactly(List.of("E. coli", "Ceftriaxone", "3", "1", "1", "60.00"),
                List.of("E. coli", "MERO", "3", "0", "0", "100.00"), List.of("S. aureus", "Vancomycine", "1", "0", "0", ""));
        assertThat(filtresRecus).containsExactly(new ResistancesCumulees.Filtres(Set.of(), Set.of("MERO")));
        assertThat(source.filtres()).containsExactly("organismes", "antimicrobiens");
        assertThat(source.regroupements()).containsExactly("ORGANISME_ANTIMICROBIEN");
        assertThat(source.type()).isEqualTo(TypeRapport.RESISTANCE);
    }

    @Test
    void doitPrendreLeLibelleFrancaisPuisLeCodeEnRepli() {
        // Act
        List<String> libelles = List.of(Cellules.libelle(Map.of("fr-CA", "Durée"), "en-CA", "DUREE"),
                Cellules.libelle(Map.of(), "en-CA", "DUREE"), Cellules.libelle(Map.of("en-CA", "Duration"), "en-CA", "DUREE"));

        // Assert
        assertThat(libelles).containsExactly("Durée", "DUREE", "Duration");
    }

    @Test
    void doitArrondirLesDecimalesAuPlusProche() {
        // Act
        List<String> valeurs = List.of(Cellules.decimal(new BigDecimal("0.125")), Cellules.decimal(Optional.empty()),
                Cellules.nombre(1_234_567L));

        // Assert
        assertThat(valeurs).containsExactly("0.13", "", "1234567");
    }
}
