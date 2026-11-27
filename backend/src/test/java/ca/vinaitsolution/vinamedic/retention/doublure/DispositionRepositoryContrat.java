package ca.vinaitsolution.vinamedic.retention.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.retention.application.port.DispositionLecture;
import ca.vinaitsolution.vinamedic.retention.application.vue.DispositionVue;
import ca.vinaitsolution.vinamedic.retention.domaine.entite.Disposition;
import ca.vinaitsolution.vinamedic.retention.domaine.exception.DispositionIntrouvable;
import ca.vinaitsolution.vinamedic.retention.domaine.port.DispositionRepository;
import ca.vinaitsolution.vinamedic.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinamedic.retention.domaine.valeur.DispositionId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.retention.doublure.RetentionFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des demandes de disposition (MT-08 c), exécuté contre la doublure et contre Spring Data JPA / PostgreSQL (LSP). */
public interface DispositionRepositoryContrat {

    DispositionRepository dispositions();

    DispositionLecture lecture();

    private static Disposition demandee(LocataireId locataire) {
        return Disposition.demander(new Disposition.Demande(new DispositionId(UUID.randomUUID()), locataire, CategorieRetention.SEJOURS_CLOS,
                new Acteur("archiviste-1"), MAINTENANT));
    }

    @Test
    default void doitRelireUneDemandeDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Disposition disposition = demandee(locataire);

        // Act
        dispositions().ajouter(disposition);

        // Assert
        assertThat(dispositions().charger(locataire, disposition.demande().id())).get().usingRecursiveComparison().isEqualTo(disposition);
        assertThat(dispositions().charger(new LocataireId(UUID.randomUUID()), disposition.demande().id())).isEmpty();
    }

    @Test
    default void doitConserverLApprobationEtLaLister() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Disposition disposition = demandee(locataire);
        dispositions().ajouter(disposition);
        disposition.approuver(new Disposition.Approbation(new Acteur("archiviste-2"), MAINTENANT.plusSeconds(60), 42));

        // Act
        dispositions().mettreAJour(disposition);

        // Assert
        assertThat(lecture().lister(locataire, new Pagination(1, 20)).elements()).singleElement().satisfies(vue -> {
            assertThat(vue.famille()).isEqualTo("CLINIQUE");
            assertThat(vue.demande().par()).isEqualTo("archiviste-1");
            assertThat(vue.approbation()).contains(new DispositionVue.Approbation("archiviste-2", MAINTENANT.plusSeconds(60), 42));
        });
        assertThat(lecture().lister(new LocataireId(UUID.randomUUID()), new Pagination(1, 20)).elements()).isEmpty();
    }

    @Test
    default void doitRefuserDeMettreAJourUneDemandeAbsente() {
        // Arrange
        Disposition absente = new Disposition(new Disposition.Demande(new DispositionId(UUID.randomUUID()),
                new LocataireId(UUID.randomUUID()), CategorieRetention.SEJOURS_CLOS, new Acteur("archiviste-1"), MAINTENANT), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(DispositionIntrouvable.class).isThrownBy(() -> dispositions().mettreAJour(absente));
    }
}
