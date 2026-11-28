package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.DefiSecondFacteurJpa;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.mappeur.AnnuairePersistanceMappeur;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Une ligne altérée en base (méthode inconnue) ne donne jamais un défi utilisable (ADR 0045). */
class AnnuairePersistanceMappeurTest {

    @Test
    void doitEcarterUnDefiDontLaMethodeEstInconnue() {
        // Arrange
        DefiSecondFacteurJpa ligne = new DefiSecondFacteurJpa(new DefiSecondFacteurJpa.Valeurs("e".repeat(64), UUID.randomUUID(),
                UUID.randomUUID(), "oidc", 0, Instant.EPOCH, 0));

        // Act
        Optional<DefiSecondFacteur> defi = AnnuairePersistanceMappeur.defi(ligne);

        // Assert
        assertThat(defi).isEmpty();
    }
}
