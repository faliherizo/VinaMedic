package ca.vinaitsolution.vinamedic.decision.application;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.UnitesTropPeuplees;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Filtre par unité des alertes (VM-26, ADR 0065) : unité courante de l'usager, parcours désactivé, refus au-delà de la borne. */
class UsagersDesUnitesTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID unite = UUID.randomUUID();
    private final UUID usager = UUID.randomUUID();

    @Test
    void doitNeRienRestreindreSansFiltreDUnite() {
        // Arrange
        Sejours sejours = new Sejours(new LotSejoursEnCoursVue(List.of(), false));
        UsagersDesUnites resolution = new UsagersDesUnites(sejours, ignore -> Set.of());

        // Act
        Optional<Set<PatientRef>> usagers = resolution.resoudre(locataire, Set.of());

        // Assert
        assertThat(usagers).isEmpty();
        assertThat(sejours.unitesLues).isEmpty();
    }

    @Test
    void doitRendreLesUsagersEnSejourDansLesUnites() {
        // Arrange
        Sejours sejours = new Sejours(new LotSejoursEnCoursVue(List.of(sejour(usager)), false));
        UsagersDesUnites resolution = new UsagersDesUnites(sejours, ignore -> Set.of());

        // Act
        Optional<Set<PatientRef>> usagers = resolution.resoudre(locataire, Set.of(unite));

        // Assert
        assertThat(usagers).contains(Set.of(new PatientRef(usager)));
        assertThat(sejours.unitesLues).containsExactly(unite.toString());
    }

    @Test
    void doitNeRetenirAucunUsagerQuandLeParcoursEstDesactive() {
        // Arrange
        Sejours sejours = new Sejours(new LotSejoursEnCoursVue(List.of(sejour(usager)), false));
        UsagersDesUnites resolution = new UsagersDesUnites(sejours, ignore -> Set.of("parcours"));

        // Act
        Optional<Set<PatientRef>> usagers = resolution.resoudre(locataire, Set.of(unite));

        // Assert
        assertThat(usagers).contains(Set.of());
        assertThat(sejours.unitesLues).isEmpty();
    }

    @Test
    void doitRefuserDesUnitesTropPeuplees() {
        // Arrange
        UsagersDesUnites resolution = new UsagersDesUnites(new Sejours(new LotSejoursEnCoursVue(List.of(sejour(usager)), true)),
                ignore -> Set.of());

        // Act & Assert
        assertThatThrownBy(() -> resolution.resoudre(locataire, Set.of(unite))).isInstanceOf(UnitesTropPeuplees.class)
                .extracting(exception -> ((UnitesTropPeuplees) exception).code()).isEqualTo(UnitesTropPeuplees.CODE);
    }

    private SejourEnCoursVue sejour(UUID patient) {
        return new SejourEnCoursVue(UUID.randomUUID(), patient, UUID.randomUUID(),
                new SejourEnCoursVue.Localisation(Optional.of(unite), Optional.empty()),
                new SejourEnCoursVue.Periode(LocalDateTime.parse("2026-11-01T09:00"), Optional.empty()), SejourEnCoursVue.Clinique.VIDE);
    }

    /** Port des séjours en cours qui rend un lot préparé pour chaque unité et retient les unités lues. */
    private static final class Sejours implements SejoursEnCours {

        private final LotSejoursEnCoursVue lot;
        private final List<String> unitesLues = new ArrayList<>();

        Sejours(LotSejoursEnCoursVue lot) {
            this.lot = lot;
        }

        @Override
        public LotSejoursEnCoursVue dansLUnite(LocataireId locataire, String uniteId, int limite) {
            unitesLues.add(uniteId);
            return lot;
        }

        @Override
        public LotSejoursEnCoursVue deLaSpecialite(LocataireId locataire, String specialiteCode, int limite) {
            return lot;
        }

        @Override
        public List<SejourEnCoursVue> derniersDe(LocataireId locataire, Set<String> patients) {
            return List.of();
        }

        @Override
        public List<CliniqueVue.CodeVue> specialitesEnCours(LocataireId locataire) {
            return List.of();
        }
    }
}
