package ca.vinaitsolution.vinamedic.laboratoire.application;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.EvenementsLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LectureEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.CompterEvenementsRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.CompterEvenementsGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ComptesEvenementsVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.LotEvenementsVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Compte des événements positifs (VM-16b, ADR 0059) : premier événement de chaque usager par analyse, périmètre situé par les
 * présences du parcours au prélèvement, bornes marquées.
 */
class CompterEvenementsTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final LocalDate DU = LocalDate.parse("2026-11-01");
    private static final LocalDate AU = LocalDate.parse("2026-11-30");
    private static final UUID TOXINE = UUID.fromString("5e160000-0000-4000-8000-0000000000a1");
    private static final UUID ANTIGENE = UUID.fromString("5e160000-0000-4000-8000-0000000000a2");
    private static final UUID NORD = UUID.randomUUID();
    private static final UUID SEPT_NORD = UUID.randomUUID();
    private static final UUID SEJOUR = UUID.randomUUID();
    private static final UUID USAGER = UUID.randomUUID();
    private static final LocalDateTime LE_3 = LocalDateTime.parse("2026-11-03T08:00");

    private final List<LectureEvenements.Fenetre> fenetres = new ArrayList<>();
    private final List<PresencesUnites.Perimetre> perimetres = new ArrayList<>();

    private LectureEvenements lus(LotEvenementsVue lot) {
        return (locataire, fenetre, analyses, limite) -> {
            fenetres.add(fenetre);
            return new LotEvenementsVue(lot.elements().stream().filter(evenement -> analyses.contains(evenement.analyse())).toList(),
                    lot.depasse());
        };
    }

    private PresencesUnites presences(LotPresencesVue lot) {
        return (locataire, perimetre, periode, limite) -> {
            perimetres.add(perimetre);
            return lot;
        };
    }

    private static final RepertoireInstallations REPERTOIRE = new RepertoireInstallations() {
        @Override
        public Optional<InstallationVue> installation(LocataireId locataire, String installationId) {
            return Optional.empty();
        }

        @Override
        public Optional<UniteVue> unite(LocataireId locataire, String installationId, String codeUnite) {
            return Optional.empty();
        }

        @Override
        public List<InstallationVue> installations(LocataireId locataire) {
            return List.of();
        }

        @Override
        public List<UniteVue> unites(LocataireId locataire) {
            return List.of(new UniteVue(SEPT_NORD, NORD, "7N", "7e Nord"), new UniteVue(UUID.randomUUID(), UUID.randomUUID(), "1S", "1er Sud"));
        }
    };

    private static LotEvenementsVue.Evenement evenement(UUID usager, Optional<UUID> sejour, UUID analyse, LocalDateTime le) {
        return new LotEvenementsVue.Evenement(usager, sejour, analyse, le);
    }

    private static PresenceUniteVue presence(UUID sejour, LocalDateTime debut, LocalDateTime fin) {
        return new PresenceUniteVue(sejour, USAGER, NORD, SEPT_NORD, debut, fin);
    }

    private static CompterEvenementsRequete requete(Set<String> analyses, Set<String> installations, Set<String> unites) {
        return new CompterEvenementsRequete(LOCATAIRE, DU, AU, new EvenementsLaboratoire.Criteres(analyses, installations, unites));
    }

    private CompterEvenementsGestionnaire gestionnaire(LotEvenementsVue evenements, LotPresencesVue presences) {
        return new CompterEvenementsGestionnaire(lus(evenements), presences(presences), REPERTOIRE);
    }

    @Test
    void doitCompterLePremierEvenementDeChaqueUsagerParAnalyseSurToutLeTenant() {
        // Arrange
        UUID autre = UUID.randomUUID();
        CompterEvenementsGestionnaire compte = gestionnaire(new LotEvenementsVue(List.of(
                evenement(USAGER, Optional.empty(), TOXINE, LE_3), evenement(USAGER, Optional.empty(), TOXINE, LE_3.plusDays(4)),
                evenement(autre, Optional.of(SEJOUR), TOXINE, LE_3), evenement(USAGER, Optional.empty(), ANTIGENE, LE_3)), false),
                new LotPresencesVue(List.of(), false));

        // Act
        ComptesEvenementsVue comptes = compte.traiter(requete(Set.of(TOXINE.toString(), ANTIGENE.toString()), Set.of(), Set.of()));

        // Assert
        assertThat(comptes).isEqualTo(new ComptesEvenementsVue(List.of(new ComptesEvenementsVue.Compte(TOXINE.toString(), 2),
                new ComptesEvenementsVue.Compte(ANTIGENE.toString(), 1)), false));
        assertThat(comptes.total()).isEqualTo(3);
        assertThat(fenetres).containsExactly(new LectureEvenements.Fenetre(DU.atStartOfDay(), LocalDate.parse("2026-12-01").atStartOfDay()));
        assertThat(perimetres).isEmpty();
    }

    @Test
    void doitSituerLEvenementParLaPresenceDeSonSejourDansUneUniteDeLInstallationAuPrelevement() {
        // Arrange
        UUID ailleurs = UUID.randomUUID();
        CompterEvenementsGestionnaire compte = gestionnaire(new LotEvenementsVue(List.of(
                evenement(USAGER, Optional.of(SEJOUR), TOXINE, LE_3),
                evenement(UUID.randomUUID(), Optional.of(SEJOUR), TOXINE, LE_3.plusDays(10)),
                evenement(UUID.randomUUID(), Optional.of(ailleurs), TOXINE, LE_3),
                evenement(UUID.randomUUID(), Optional.empty(), TOXINE, LE_3)), false),
                new LotPresencesVue(List.of(presence(SEJOUR, LE_3.minusDays(1), LE_3.plusDays(1))), false));

        // Act
        ComptesEvenementsVue comptes = compte.traiter(requete(Set.of(TOXINE.toString()), Set.of(NORD.toString()), Set.of()));

        // Assert
        assertThat(comptes.total()).isEqualTo(1);
        assertThat(perimetres).containsExactly(PresencesUnites.Perimetre.unites(Set.of(SEPT_NORD.toString())));
    }

    @Test
    void doitTenirLaFinDeLaPresenceCommeExclueEtLeDebutCommeInclus() {
        // Arrange
        CompterEvenementsGestionnaire compte = gestionnaire(new LotEvenementsVue(List.of(
                evenement(USAGER, Optional.of(SEJOUR), TOXINE, LE_3), evenement(UUID.randomUUID(), Optional.of(SEJOUR), TOXINE, LE_3.plusDays(1))),
                false), new LotPresencesVue(List.of(presence(SEJOUR, LE_3, LE_3.plusDays(1))), false));

        // Act
        ComptesEvenementsVue comptes = compte.traiter(requete(Set.of(TOXINE.toString()), Set.of(), Set.of(SEPT_NORD.toString())));

        // Assert
        assertThat(comptes.total()).isEqualTo(1);
    }

    @Test
    void doitNeRienCompterSansAnalyseLisibleNiUniteConnue() {
        // Arrange
        CompterEvenementsGestionnaire compte = gestionnaire(new LotEvenementsVue(List.of(evenement(USAGER, Optional.of(SEJOUR), TOXINE,
                LE_3)), false), new LotPresencesVue(List.of(), false));

        // Act
        List<ComptesEvenementsVue> comptes = List.of(compte.traiter(requete(Set.of("pas-un-uuid"), Set.of(), Set.of())),
                compte.traiter(requete(Set.of(TOXINE.toString()), Set.of(UUID.randomUUID().toString(), "illisible"), Set.of())));

        // Assert
        assertThat(comptes).extracting(ComptesEvenementsVue::total).containsExactly(0L, 0L);
        assertThat(fenetres).hasSize(1);
        assertThat(perimetres).isEmpty();
    }

    @Test
    void doitMarquerDepasseQuandLesEvenementsOuLesPresencesAtteignentLeurBorne() {
        // Arrange
        CompterEvenementsGestionnaire evenementsDepasses = gestionnaire(new LotEvenementsVue(List.of(), true),
                new LotPresencesVue(List.of(), false));
        CompterEvenementsGestionnaire presencesDepassees = gestionnaire(new LotEvenementsVue(List.of(), false),
                new LotPresencesVue(List.of(), true));

        // Act
        List<ComptesEvenementsVue> comptes = List.of(evenementsDepasses.traiter(requete(Set.of(TOXINE.toString()), Set.of(), Set.of())),
                presencesDepassees.traiter(requete(Set.of(TOXINE.toString()), Set.of(), Set.of(SEPT_NORD.toString()))));

        // Assert
        assertThat(comptes).containsOnly(ComptesEvenementsVue.DEPASSE);
    }
}
