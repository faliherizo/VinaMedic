package ca.vinaitsolution.vinamedic.decision.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireConformiteProphylaxieRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireConformiteProphylaxieGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.service.CalculConformiteProphylaxie;
import ca.vinaitsolution.vinamedic.decision.application.vue.ConformiteProphylaxieVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VolumeProphylaxieDepasse;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CodeRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.StatutVersion;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;
import ca.vinaitsolution.vinamedic.decision.doublure.ChirurgiesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.APPROBATEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.INCISION;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.SAISISSEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.prise;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * VM-11 CA-8 (EF-28, surveillance qualitative) : conformité d'une période par règle d'antibioprophylaxie en vigueur le jour de
 * chaque incision, taux au dixième, règles d'autres stratégies ignorées, contexte lu une fois par usager, bornes refusées.
 */
class ConformiteProphylaxieGestionnaireTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ChirurgiesMemoire chirurgies = new ChirurgiesMemoire();
    private final ReglesMemoire regles = new ReglesMemoire();
    private final VoisinsDecision voisins = new VoisinsDecision();
    private final LireConformiteProphylaxieGestionnaire conformite = new LireConformiteProphylaxieGestionnaire(
            new CalculConformiteProphylaxie.Sources(chirurgies, regles, voisins, PolitiquesProphylaxie.livrees()),
            new HorlogeReglable(MAINTENANT));

    /** Règle dont l'unique version, approuvée, est en vigueur depuis le jour donné. */
    private void regle(String code, TypeCritere strategie, Map<String, String> parametres, LocalDate effetDu) {
        ContenuRegle contenu = DecisionFabrique.contenu(strategie, parametres, effetDu);
        VersionRegle version = new VersionRegle(1, contenu, new Signature(REDACTEUR, MAINTENANT), StatutVersion.APPROUVEE,
                Optional.of(new Signature(APPROBATEUR, MAINTENANT)), Optional.empty());
        regles.ajouter(new RegleDepistage(new RegleDepistage.Identite(new RegleId(UUID.randomUUID()), locataire, new CodeRegle(code)),
                DecisionFabrique.LIBELLES, List.of(version), Revision.initiale(REDACTEUR, MAINTENANT)));
    }

    private PatientRef operer(LocalDateTime incision) {
        PatientRef patient = new PatientRef(UUID.randomUUID());
        operer(patient, incision);
        return patient;
    }

    private void operer(PatientRef patient, LocalDateTime incision) {
        Chirurgie chirurgie = new Chirurgie(new Chirurgie.Identite(new ChirurgieId(UUID.randomUUID()), locataire, patient),
                new Chirurgie.Faits("ORTHO-PTH", incision, incision.plusHours(2), Chirurgie.SAISIE), new Chirurgie.Enregistrement(
                        new Signature(SAISISSEUR, MAINTENANT), Optional.empty(), Revision.initiale(SAISISSEUR, MAINTENANT)));
        chirurgies.ajouter(chirurgie);
        voisins.actes(patient, List.of(chirurgie.acte()));
    }

    private LireConformiteProphylaxieRequete periode(LocalDate du, LocalDate au) {
        return new LireConformiteProphylaxieRequete(locataire, du, au);
    }

    @Test
    void doitCompterParRegleLesChirurgiesConformesNonConformesEtSansObjet() {
        // Arrange
        regle("MOMENT", TypeCritere.PROPHYLAXIE_MOMENT, Map.of("fenetreJours", "7", "minutesAvantMax", "60"),
                AUJOURDHUI.minusDays(30));
        regle("CHOIX", TypeCritere.PROPHYLAXIE_CHOIX, Map.of("fenetreJours", "7", "moleculesRecommandees", "CEFAZ"),
                AUJOURDHUI.minusDays(30));
        regle("TROP-RECENTE", TypeCritere.PROPHYLAXIE_MOMENT, Map.of("fenetreJours", "7", "minutesAvantMax", "60"), AUJOURDHUI);
        regle("DUREE", TypeCritere.DUREE_DEPASSEE, Map.of("dureeMaxJours", "7"), AUJOURDHUI.minusDays(30));
        PatientRef conforme = operer(INCISION);
        operer(INCISION.plusHours(1));
        voisins.prises(conforme, List.of(prise("CEFAZ", INCISION.minusMinutes(30))));

        // Act
        ConformiteProphylaxieVue vue = conformite.traiter(periode(AUJOURDHUI.minusDays(7), AUJOURDHUI));

        // Assert
        assertThat(vue.chirurgies()).isEqualTo(2);
        assertThat(vue.regles()).extracting(ConformiteProphylaxieVue.Regle::code).containsExactly("CHOIX", "MOMENT");
        assertThat(vue.regles().get(1)).satisfies(moment -> {
            assertThat(moment.strategie()).isEqualTo("PROPHYLAXIE_MOMENT");
            assertThat(moment.conformes()).isEqualTo(1);
            assertThat(moment.nonConformes()).isEqualTo(1);
            assertThat(moment.jugees()).isEqualTo(2);
            assertThat(moment.tauxConformite()).contains(new BigDecimal("50.0"));
        });
        assertThat(vue.regles().getFirst()).satisfies(choix -> {
            assertThat(choix.sansObjet()).isEqualTo(1);
            assertThat(choix.tauxConformite()).contains(new BigDecimal("100.0"));
        });
    }

    @Test
    void doitLireUneSeuleFoisLeContexteDUnUsagerOpereDeuxFoisLeMemeJour() {
        // Arrange
        regle("MOMENT", TypeCritere.PROPHYLAXIE_MOMENT, Map.of("fenetreJours", "7", "minutesAvantMax", "60"),
                AUJOURDHUI.minusDays(30));
        PatientRef patient = operer(INCISION);
        operer(patient, INCISION.plusHours(3));

        // Act
        ConformiteProphylaxieVue vue = conformite.traiter(periode(AUJOURDHUI.minusDays(7), AUJOURDHUI));

        // Assert
        assertThat(vue.chirurgies()).isEqualTo(2);
        assertThat(voisins.contextesLus()).isEqualTo(1);
    }

    @Test
    void doitJugerUneChirurgieAncienneAuTrentiemeJourApresSonIncision() {
        // Arrange
        regle("MOMENT", TypeCritere.PROPHYLAXIE_MOMENT, Map.of("fenetreJours", "7", "minutesAvantMax", "60"),
                AUJOURDHUI.minusDays(90));
        operer(AUJOURDHUI.minusDays(60).atTime(8, 0));

        // Act
        ConformiteProphylaxieVue vue = conformite.traiter(periode(AUJOURDHUI.minusDays(70), AUJOURDHUI.minusDays(50)));

        // Assert
        assertThat(vue.regles()).singleElement().satisfies(moment -> assertThat(moment.nonConformes()).isEqualTo(1));
    }

    @Test
    void doitNommerLesDeuxBornesAbsentes() {
        // Arrange
        LireConformiteProphylaxieRequete incomplete = periode(null, null);

        // Act & Assert
        assertThatThrownBy(() -> conformite.traiter(incomplete)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).extracting(e -> e.champ()).containsExactly("du", "au"));
    }

    @ParameterizedTest(name = "du {0} jours avant à {1} jours avant")
    @CsvSource({"0,1", "92,0"})
    void doitRefuserUnePeriodeInverseeOuTropLongue(int du, int au) {
        // Arrange
        LireConformiteProphylaxieRequete requete = periode(AUJOURDHUI.minusDays(du), AUJOURDHUI.minusDays(au));

        // Act & Assert
        assertThatThrownBy(() -> conformite.traiter(requete)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitAccepterUnePeriodeDeQuatreVingtDouzeJours() {
        // Arrange
        LireConformiteProphylaxieRequete requete = periode(AUJOURDHUI.minusDays(91), AUJOURDHUI);

        // Act
        ConformiteProphylaxieVue vue = conformite.traiter(requete);

        // Assert
        assertThat(vue.chirurgies()).isZero();
    }

    @Test
    void doitRefuserUnePeriodeDePlusDeCinqCentsChirurgies() {
        // Arrange
        IntStream.range(0, LireConformiteProphylaxieGestionnaire.CHIRURGIES_MAXIMUM + 1)
                .forEach(rang -> operer(INCISION.minusMinutes(rang)));
        LireConformiteProphylaxieRequete requete = periode(AUJOURDHUI.minusDays(7), AUJOURDHUI);

        // Act & Assert
        assertThatThrownBy(() -> conformite.traiter(requete)).isInstanceOf(VolumeProphylaxieDepasse.class);
    }
}
