package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique;
import ca.vinaitsolution.vinamedic.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinamedic.retention.application.port.Archivage;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CA-8 : catégorie de rétention {@code INTERVENTIONS} (famille clinique, ADR 0051) sur PostgreSQL réel — l'intervention échue et
 * tout son historique sont copiés dans l'archive puis retirés, malgré l'ajout seul ; une intervention récente reste ; l'archive se
 * dispose ensuite.
 */
class ArchivageInterventionsTest extends IntegrationPostgres {

    private final UUID locataire = UUID.randomUUID();

    @Autowired
    private InterventionRepository interventions;

    @Autowired
    private Archivage archivage;

    @Autowired
    private ArchiveLecture archive;

    @Test
    void doitArchiverLInterventionEchueAvecSonHistorique() {
        // Arrange
        Intervention echue = InterventionFabrique.consignee(new LocataireId(locataire));
        interventions.ajouter(echue);
        DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), locataire);

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "INTERVENTIONS", Instant.parse("2026-07-01T00:00:00Z"), 1000);

        // Assert
        assertThat(archivees).isEqualTo(1);
        assertThat(donnees.compter("intervention.intervention")).isZero();
        assertThat(donnees.compter("intervention.entree")).isZero();
        assertThat(archive.lister(new LocataireId(locataire), Optional.of("INTERVENTIONS"), new Pagination(1, 20)).elements())
                .singleElement().satisfies(document -> {
                    assertThat(document.famille()).isEqualTo("CLINIQUE");
                    assertThat(document.sourceId()).isEqualTo(echue.id().valeur());
                });
        assertThat(archivage.disposer(new LocataireId(locataire), "INTERVENTIONS", Instant.now().plusSeconds(60), 1000)).isEqualTo(1);
    }

    @Test
    void doitGarderLInterventionRecente() {
        // Arrange
        interventions.ajouter(InterventionFabrique.consignee(new LocataireId(locataire)));

        // Act
        int archivees = archivage.archiver(new LocataireId(locataire), "INTERVENTIONS", Instant.parse("2026-01-01T00:00:00Z"), 1000);

        // Assert
        assertThat(archivees).isZero();
        assertThat(new DonneesInterventionEssai(proprietaire(), locataire).compter("intervention.entree")).isEqualTo(1);
    }
}
