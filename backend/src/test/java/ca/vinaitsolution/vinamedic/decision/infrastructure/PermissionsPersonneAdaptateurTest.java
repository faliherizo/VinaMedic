package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.decision.infrastructure.session.adaptateur.PermissionsPersonneAdaptateur;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Les permissions de la personne sont les autorités de la requête ; sans authentification, aucune (refus par défaut). */
class PermissionsPersonneAdaptateurTest {

    @AfterEach
    void oublier() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doitRendreLesAutoritesDeLaRequete() {
        // Arrange
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("pharmacienne", "",
                "decision.alertes.traiter", "intervention.creer"));

        // Act
        Set<String> permissions = new PermissionsPersonneAdaptateur().permissions();

        // Assert
        assertThat(permissions).containsExactlyInAnyOrder("decision.alertes.traiter", "intervention.creer");
    }

    @Test
    void doitNeRienAccorderHorsRequeteAuthentifiee() {
        // Arrange
        SecurityContextHolder.clearContext();

        // Act
        Set<String> permissions = new PermissionsPersonneAdaptateur().permissions();

        // Assert
        assertThat(permissions).isEmpty();
    }
}
