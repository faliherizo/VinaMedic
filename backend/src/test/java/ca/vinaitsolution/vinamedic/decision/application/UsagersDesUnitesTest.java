package ca.vinaitsolution.vinamedic.decision.application;

import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.service.UnitesAutorisees;
import ca.vinaitsolution.vinamedic.decision.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.UnitesTropPeuplees;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.UsagersEnSejourVue;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Filtre par unité des alertes (VM-26, ADR 0065) : unité courante de l'usager, unités de la portée d'installation seulement (MT-07),
 * parcours désactivé, refus au-delà de la borne.
 */
class UsagersDesUnitesTest {

    private static final String LIRE = "decision.alertes.lire";

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID installationA = UUID.randomUUID();
    private final UUID installationB = UUID.randomUUID();
    private final UUID uniteA = UUID.randomUUID();
    private final UUID uniteB = UUID.randomUUID();
    private final UUID usager = UUID.randomUUID();
    private final Structure structure = new Structure(List.of(new UniteVue(uniteA, installationA, "MED", "Médecine"),
            new UniteVue(uniteB, installationB, "CHIR", "Chirurgie")));

    private UsagersDesUnites resolution(Sejours sejours, Set<String> inactifs, Optional<Set<UUID>> portee) {
        PorteeUtilisateur utilisateur = permission -> LIRE.equals(permission) ? portee : Optional.of(Set.of());
        return new UsagersDesUnites(sejours, ignore -> inactifs, new UnitesAutorisees(structure, utilisateur, LIRE));
    }

    @Test
    void doitNeRienRestreindreSansFiltreDUnite() {
        // Arrange
        Sejours sejours = new Sejours(new UsagersEnSejourVue(Set.of(usager), false));

        // Act
        Optional<Set<PatientRef>> usagers = resolution(sejours, Set.of(), Optional.empty()).resoudre(locataire, Set.of());

        // Assert
        assertThat(usagers).isEmpty();
        assertThat(sejours.unitesLues).isEmpty();
    }

    @Test
    void doitRendreLesUsagersEnSejourDansLesUnitesDuTenantEntier() {
        // Arrange
        Sejours sejours = new Sejours(new UsagersEnSejourVue(Set.of(usager), false));

        // Act
        Optional<Set<PatientRef>> usagers = resolution(sejours, Set.of(), Optional.empty()).resoudre(locataire, Set.of(uniteA, uniteB));

        // Assert
        assertThat(usagers).contains(Set.of(new PatientRef(usager)));
        assertThat(sejours.unitesLues).containsExactly(Set.of(uniteA.toString(), uniteB.toString()));
    }

    @Test
    void doitNeLireQueLesUnitesDeLaPorteeDInstallation() {
        // Arrange
        Sejours sejours = new Sejours(new UsagersEnSejourVue(Set.of(usager), false));

        // Act
        Optional<Set<PatientRef>> usagers = resolution(sejours, Set.of(), Optional.of(Set.of(installationA)))
                .resoudre(locataire, Set.of(uniteA, uniteB));

        // Assert
        assertThat(usagers).contains(Set.of(new PatientRef(usager)));
        assertThat(sejours.unitesLues).containsExactly(Set.of(uniteA.toString()));
    }

    @Test
    void doitNeRetenirAucunUsagerPourUneUniteHorsDeLaPortee() {
        // Arrange
        Sejours sejours = new Sejours(new UsagersEnSejourVue(Set.of(usager), false));

        // Act
        Optional<Set<PatientRef>> usagers = resolution(sejours, Set.of(), Optional.of(Set.of(installationA)))
                .resoudre(locataire, Set.of(uniteB));

        // Assert
        assertThat(usagers).contains(Set.of());
        assertThat(sejours.unitesLues).isEmpty();
    }

    @Test
    void doitNeRetenirAucunUsagerQuandLeParcoursEstDesactive() {
        // Arrange
        Sejours sejours = new Sejours(new UsagersEnSejourVue(Set.of(usager), false));

        // Act
        Optional<Set<PatientRef>> usagers = resolution(sejours, Set.of("parcours"), Optional.empty()).resoudre(locataire, Set.of(uniteA));

        // Assert
        assertThat(usagers).contains(Set.of());
        assertThat(sejours.unitesLues).isEmpty();
    }

    @Test
    void doitRefuserDesUnitesTropPeuplees() {
        // Arrange
        UsagersDesUnites resolution = resolution(new Sejours(new UsagersEnSejourVue(Set.of(usager), true)), Set.of(), Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> resolution.resoudre(locataire, Set.of(uniteA))).isInstanceOf(UnitesTropPeuplees.class)
                .extracting(exception -> ((UnitesTropPeuplees) exception).code()).isEqualTo(UnitesTropPeuplees.CODE);
    }

    @Test
    void doitProposerLesUnitesDeLaPorteeSeulement() {
        // Arrange
        PorteeUtilisateur utilisateur = permission -> Optional.of(Set.of(installationB));

        // Act
        List<UniteVue> proposees = new UnitesAutorisees(structure, utilisateur, LIRE).proposees(locataire);

        // Assert
        assertThat(proposees).extracting(UniteVue::id).containsExactly(uniteB);
    }

    /** Port des séjours en cours qui rend un ensemble préparé et retient les unités demandées. */
    private static final class Sejours implements SejoursEnCours {

        private final UsagersEnSejourVue usagers;
        private final List<Set<String>> unitesLues = new ArrayList<>();

        Sejours(UsagersEnSejourVue usagers) {
            this.usagers = usagers;
        }

        @Override
        public UsagersEnSejourVue usagersDansLesUnites(LocataireId locataire, Set<String> unites, int limite) {
            unitesLues.add(Set.copyOf(unites));
            return usagers;
        }

        @Override
        public LotSejoursEnCoursVue dansLUnite(LocataireId locataire, String uniteId, int limite) {
            return new LotSejoursEnCoursVue(List.of(), false);
        }

        @Override
        public LotSejoursEnCoursVue deLaSpecialite(LocataireId locataire, String specialiteCode, int limite) {
            return new LotSejoursEnCoursVue(List.of(), false);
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

    /** Structure réduite aux unités lues par la portée. */
    private record Structure(List<UniteVue> unites) implements RepertoireInstallations {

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
            return unites;
        }
    }
}
