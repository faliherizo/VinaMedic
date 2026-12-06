package ca.vinaitsolution.vinamedic.intervention.application;

import ca.vinaitsolution.vinamedic.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.service.LieuxDesUsagers;
import ca.vinaitsolution.vinamedic.intervention.application.service.UnitesAutorisees;
import ca.vinaitsolution.vinamedic.intervention.application.vue.LieuUsagerVue;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.UsagersEnSejourVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lieu des usagers d'une page d'interventions (VM-27, EF-17) : séjour en cours et unité du dernier mouvement effectif, nommés par le
 * répertoire ; portée d'installation (règle 8) ; usager sorti, sans séjour ou sans unité ; parcours désactivé ; lecture en lot.
 */
class LieuxDesUsagersTest {

    private static final String LIRE = "intervention.lire";
    private static final LocalDateTime ADMISSION = LocalDateTime.parse("2026-11-20T08:40");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID hull = UUID.randomUUID();
    private final UUID gatineau = UUID.randomUUID();
    private final UUID medecine = UUID.randomUUID();
    private final UUID chirurgie = UUID.randomUUID();
    private final UUID usagerHull = UUID.randomUUID();
    private final UUID usagerGatineau = UUID.randomUUID();
    private final Structure structure = new Structure();

    private LieuxDesUsagers lieux(Sejours sejours, Set<String> inactifs, Optional<Set<UUID>> portee) {
        PorteeUtilisateur utilisateur = permission -> LIRE.equals(permission) ? portee : Optional.of(Set.of());
        return new LieuxDesUsagers(sejours, ignore -> inactifs, new UnitesAutorisees(structure, utilisateur, LIRE));
    }

    private static SejourEnCoursVue sejour(UUID usager, UUID installation, Optional<UUID> unite, Optional<LocalDateTime> sortie) {
        return new SejourEnCoursVue(UUID.randomUUID(), usager, installation, new SejourEnCoursVue.Localisation(unite,
                unite.map(ignore -> ADMISSION)), new SejourEnCoursVue.Periode(ADMISSION, sortie), SejourEnCoursVue.Clinique.VIDE);
    }

    private Sejours deuxSejoursEnCours() {
        return new Sejours(List.of(sejour(usagerHull, hull, Optional.of(medecine), Optional.empty()),
                sejour(usagerGatineau, gatineau, Optional.of(chirurgie), Optional.empty())));
    }

    @Test
    void doitNommerLInstallationEtLUniteDuSejourEnCours() {
        // Arrange
        LieuxDesUsagers lieux = lieux(deuxSejoursEnCours(), Set.of(), Optional.empty());

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux.de(locataire, Set.of(usagerHull, usagerGatineau));

        // Assert
        assertThat(parUsager).containsOnly(
                Map.entry(usagerHull, new LieuUsagerVue(hull, "HULL", Optional.of(new LieuUsagerVue.Unite(medecine, "Médecine")))),
                Map.entry(usagerGatineau, new LieuUsagerVue(gatineau, "GAT", Optional.of(new LieuUsagerVue.Unite(chirurgie, "Chirurgie")))));
    }

    @Test
    void doitLireLaPageEnUnLotEtNeNommerQueSesInstallationsEtSesUnites() {
        // Arrange
        Sejours sejours = deuxSejoursEnCours();

        // Act
        lieux(sejours, Set.of(), Optional.empty()).de(locataire, Set.of(usagerHull, usagerGatineau));

        // Assert
        assertThat(sejours.lots).containsExactly(Set.of(usagerHull.toString(), usagerGatineau.toString()));
        assertThat(structure.demandes).containsExactly(Set.of(hull, gatineau), Set.of(medecine, chirurgie));
    }

    @Test
    void doitNeDonnerAucunLieuQuandLInstallationEstInconnueDuRepertoire() {
        // Arrange
        Sejours sejours = new Sejours(List.of(sejour(usagerHull, UUID.randomUUID(), Optional.of(medecine), Optional.empty()),
                sejour(usagerGatineau, gatineau, Optional.of(chirurgie), Optional.empty())));

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux(sejours, Set.of(), Optional.empty()).de(locataire, Set.of(usagerHull, usagerGatineau));

        // Assert
        assertThat(parUsager).containsOnlyKeys(usagerGatineau);
    }

    @Test
    void doitTaireLeLieuDUnSejourHorsDeLaPorteeDInstallation() {
        // Arrange
        LieuxDesUsagers lieux = lieux(deuxSejoursEnCours(), Set.of(), Optional.of(Set.of(hull)));

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux.de(locataire, Set.of(usagerHull, usagerGatineau));

        // Assert
        assertThat(parUsager).containsOnlyKeys(usagerHull);
    }

    @Test
    void doitNeRienNommerQuandAucunSejourNEstDansLaPortee() {
        // Arrange
        LieuxDesUsagers lieux = lieux(deuxSejoursEnCours(), Set.of(), Optional.of(Set.of(UUID.randomUUID())));

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux.de(locataire, Set.of(usagerHull, usagerGatineau));

        // Assert
        assertThat(parUsager).isEmpty();
        assertThat(structure.demandes).isEmpty();
    }

    @Test
    void doitNeDonnerAucunLieuAUnUsagerSorti() {
        // Arrange
        Sejours sejours = new Sejours(List.of(sejour(usagerHull, hull, Optional.empty(), Optional.of(ADMISSION.plusDays(3))),
                sejour(usagerGatineau, gatineau, Optional.of(chirurgie), Optional.empty())));

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux(sejours, Set.of(), Optional.empty()).de(locataire, Set.of(usagerHull, usagerGatineau));

        // Assert
        assertThat(parUsager).containsOnlyKeys(usagerGatineau);
    }

    @Test
    void doitNeNommerQueLInstallationDUnSejourSansMouvementEffectif() {
        // Arrange
        Sejours sejours = new Sejours(List.of(sejour(usagerHull, hull, Optional.empty(), Optional.empty())));

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux(sejours, Set.of(), Optional.empty()).de(locataire, Set.of(usagerHull));

        // Assert
        assertThat(parUsager).containsOnly(Map.entry(usagerHull, new LieuUsagerVue(hull, "HULL", Optional.empty())));
    }

    @Test
    void doitTaireUneUniteInconnueDuRepertoire() {
        // Arrange
        Sejours sejours = new Sejours(List.of(sejour(usagerHull, hull, Optional.of(UUID.randomUUID()), Optional.empty())));

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux(sejours, Set.of(), Optional.empty()).de(locataire, Set.of(usagerHull));

        // Assert
        assertThat(parUsager).containsOnly(Map.entry(usagerHull, new LieuUsagerVue(hull, "HULL", Optional.empty())));
    }

    @Test
    void doitNeRienLirePourUnePageVide() {
        // Arrange
        Sejours sejours = deuxSejoursEnCours();

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux(sejours, Set.of(), Optional.empty()).de(locataire, Set.of());

        // Assert
        assertThat(parUsager).isEmpty();
        assertThat(sejours.lots).isEmpty();
    }

    @Test
    void doitNeDonnerAucunLieuQuandLeParcoursEstDesactive() {
        // Arrange
        Sejours sejours = deuxSejoursEnCours();

        // Act
        Map<UUID, LieuUsagerVue> parUsager = lieux(sejours, Set.of("parcours"), Optional.empty()).de(locataire, Set.of(usagerHull));

        // Assert
        assertThat(parUsager).isEmpty();
        assertThat(sejours.lots).isEmpty();
    }

    /** Derniers séjours préparés ; retient chaque lot d'usagers demandé. */
    private static final class Sejours implements SejoursEnCours {

        private final List<SejourEnCoursVue> derniers;
        private final List<Set<String>> lots = new ArrayList<>();

        Sejours(List<SejourEnCoursVue> derniers) {
            this.derniers = derniers;
        }

        @Override
        public List<SejourEnCoursVue> derniersDe(LocataireId locataire, Set<String> patients) {
            lots.add(Set.copyOf(patients));
            return derniers.stream().filter(sejour -> patients.contains(sejour.patientId().toString())).toList();
        }

        @Override
        public LotSejoursEnCoursVue dansLUnite(LocataireId locataire, String uniteId, int limite) {
            return new LotSejoursEnCoursVue(List.of(), false);
        }

        @Override
        public UsagersEnSejourVue usagersDansLesUnites(LocataireId locataire, Set<String> unites, int limite) {
            return UsagersEnSejourVue.AUCUN;
        }

        @Override
        public LotSejoursEnCoursVue deLaSpecialite(LocataireId locataire, String specialiteCode, int limite) {
            return new LotSejoursEnCoursVue(List.of(), false);
        }

        @Override
        public List<CliniqueVue.CodeVue> specialitesEnCours(LocataireId locataire) {
            return List.of();
        }
    }

    /**
     * Deux installations et une unité chacune ; retient chaque lecture par identifiants. Lire tout le référentiel est une faute : la
     * page ne nomme que ses propres installations et unités.
     */
    private final class Structure implements RepertoireInstallations {

        private final List<Set<UUID>> demandes = new ArrayList<>();

        @Override
        public Optional<InstallationVue> installation(LocataireId tenant, String installationId) {
            return Optional.empty();
        }

        @Override
        public Optional<UniteVue> unite(LocataireId tenant, String installationId, String codeUnite) {
            return Optional.empty();
        }

        @Override
        public List<InstallationVue> installations(LocataireId tenant) {
            throw new AssertionError("le référentiel entier des installations ne doit pas être lu");
        }

        @Override
        public List<UniteVue> unites(LocataireId tenant) {
            throw new AssertionError("le référentiel entier des unités ne doit pas être lu");
        }

        @Override
        public List<InstallationVue> installations(LocataireId tenant, Set<UUID> ids) {
            demandes.add(Set.copyOf(ids));
            return Stream.of(installation(hull, "HULL"), installation(gatineau, "GAT")).filter(vue -> ids.contains(vue.id())).toList();
        }

        @Override
        public List<UniteVue> unites(LocataireId tenant, Set<UUID> ids) {
            demandes.add(Set.copyOf(ids));
            return Stream.of(new UniteVue(medecine, hull, "MED", "Médecine"), new UniteVue(chirurgie, gatineau, "CHIR", "Chirurgie"))
                    .filter(vue -> ids.contains(vue.id())).toList();
        }

        private static InstallationVue installation(UUID id, String code) {
            return new InstallationVue(id, code, "Hôpital " + code, LocalDate.parse("2020-01-01"), Optional.empty(), true,
                    Optional.empty());
        }
    }
}
