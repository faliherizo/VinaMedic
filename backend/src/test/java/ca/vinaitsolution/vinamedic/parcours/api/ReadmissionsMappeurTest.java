package ca.vinaitsolution.vinamedic.parcours.api;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.parcours.api.dto.ReadmissionsReponse;
import ca.vinaitsolution.vinamedic.parcours.api.mappeur.ReadmissionsMappeur;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReadmissionsMappeurTest {

    @Test
    void uneInstallationHorsPorteeNeReveleAucunSejourNiTaux() {
        // Arrange
        Pagination pagination = new Pagination(3, 25);

        // Act
        ReadmissionsReponse reponse = ReadmissionsMappeur.vide(null, pagination);

        // Assert
        assertThat(reponse).isEqualTo(new ReadmissionsReponse(0, 0, null, 30, List.of(), 3, 25, 0, 0));
    }

    @Test
    void unRapportVideReprendLeDelaiDemande() {
        // Act
        ReadmissionsReponse reponse = ReadmissionsMappeur.vide(60, new Pagination(1, 20));

        // Assert
        assertThat(reponse.delaiJours()).isEqualTo(60);
    }
}
