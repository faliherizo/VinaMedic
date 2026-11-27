package ca.vinaitsolution.vinamedic.retention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinamedic.retention.domaine.port.DureesRetentionRepository;
import ca.vinaitsolution.vinamedic.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinamedic.retention.doublure.DureesRetentionRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des politiques contre Spring Data JPA ; une catégorie retirée ou une durée hors bornes est ignorée (on conserve). */
class DureesRetentionRepositoryAdaptateurTest extends IntegrationPostgres implements DureesRetentionRepositoryContrat {

    @Autowired
    private DureesRetentionRepository politiques;

    @Override
    public DureesRetentionRepository politiques() {
        return politiques;
    }

    @Test
    void doitIgnorerUneCategorieRetireeEtUneDureeDevenueHorsBornes() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO retention.politique (locataire_id, durees) VALUES (:l, "
                + "'{\"RETIREE\": 30, \"CONSULTATIONS_SENSIBLES\": 10, \"NOTIFICATIONS\": 60}')").param("l", locataire).update();

        // Act
        DureesRetention politique = politiques.charger(new LocataireId(locataire));

        // Assert
        assertThat(politique.durees()).isEqualTo(Map.of(CategorieRetention.NOTIFICATIONS, 60));
    }
}
