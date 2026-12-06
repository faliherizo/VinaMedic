package ca.vinaitsolution.vinamedic.organisation.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.UniteId;
import ca.vinaitsolution.vinamedic.organisation.infrastructure.publication.adaptateur.RepertoireInstallationsAdaptateur;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Coût des lectures par identifiants du répertoire publié (VM-27, CA-4) : chaque méthode de {@link InstallationLecture} est une
 * requête SQL ; nommer les lieux d'une page en coûte une pour les installations et une pour les unités, quel que soit leur nombre,
 * et jamais la lecture du référentiel entier ni une lecture par installation.
 */
class RepertoireInstallationsAdaptateurTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-12-06");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final Lectures lectures = new Lectures();
    private final RepertoireInstallationsAdaptateur repertoire = new RepertoireInstallationsAdaptateur(lectures, new Horloge() {
        @Override
        public Instant maintenant() {
            return Instant.parse("2026-12-06T12:00:00Z");
        }

        @Override
        public LocalDate aujourdhui() {
            return AUJOURDHUI;
        }
    });

    private static Set<UUID> identifiants(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> UUID.randomUUID()).collect(Collectors.toSet());
    }

    @Test
    void doitLireLesInstallationsDeCentIdentifiantsEnUneSeuleRequete() {
        // Arrange
        Set<UUID> ids = identifiants(100);

        // Act
        repertoire.installations(locataire, ids);

        // Assert
        assertThat(lectures.appels).containsExactly("parIdentifiants:100:" + AUJOURDHUI);
    }

    @Test
    void doitLireLesUnitesDeCentIdentifiantsEnUneSeuleRequete() {
        // Arrange
        Set<UUID> ids = identifiants(100);

        // Act
        repertoire.unites(locataire, ids);

        // Assert
        assertThat(lectures.appels).containsExactly("unitesParIdentifiants:100");
    }

    /** Lecture de la structure qui consigne chaque requête : son nom et le nombre d'identifiants demandés. */
    private static final class Lectures implements InstallationLecture {

        private final List<String> appels = new ArrayList<>();

        @Override
        public List<InstallationVue> lister(LocataireId locataire, LocalDate aujourdhui) {
            appels.add("lister");
            return List.of();
        }

        @Override
        public Optional<InstallationVue> parIdentifiant(LocataireId locataire, InstallationId id, LocalDate aujourdhui) {
            appels.add("parIdentifiant");
            return Optional.empty();
        }

        @Override
        public List<UniteVue> unites(LocataireId locataire, InstallationId installation) {
            appels.add("unites");
            return List.of();
        }

        @Override
        public List<InstallationVue> parIdentifiants(LocataireId locataire, Set<InstallationId> ids, LocalDate aujourdhui) {
            appels.add("parIdentifiants:" + ids.size() + ":" + aujourdhui);
            return List.of();
        }

        @Override
        public List<UniteVue> unitesParIdentifiants(LocataireId locataire, Set<UniteId> ids) {
            appels.add("unitesParIdentifiants:" + ids.size());
            return List.of();
        }
    }
}
