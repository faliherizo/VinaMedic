package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.port.LotMigrationLecture;
import ca.vinaitsolution.vinamedic.integration.application.vue.LotMigrationVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.LotMigration;
import ca.vinaitsolution.vinamedic.integration.domaine.port.LotMigrationRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.BilanLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.IssueMessageLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.LotMigrationId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des rapports de lots de migration, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface LotMigrationContrat {

    LotMigrationRepository lots();

    LotMigrationLecture lecture();

    private static LotMigration lot(LocataireId locataire, String moment) {
        BilanLot bilan = BilanLot.VIDE.compter(IssueMessageLot.TRAITE, Optional.empty(), "A")
                .compter(IssueMessageLot.REJETE, Optional.of("integration.unite-inconnue"), "B");
        return new LotMigration(new LotMigrationId(UUID.randomUUID()), locataire, new LotMigration.Chargement(new CodeConnecteur("CLINIBASE-HULL"),
                Instant.parse(moment)), bilan);
    }

    @Test
    default void doitRelireLesRapportsDuTenantDuPlusRecentAuPlusAncien() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        LotMigration ancien = lot(locataire, "2026-11-01T10:00:00Z");
        LotMigration recent = lot(locataire, "2026-11-02T10:00:00Z");
        lots().ajouter(ancien);
        lots().ajouter(recent);
        lots().ajouter(lot(new LocataireId(UUID.randomUUID()), "2026-11-03T10:00:00Z"));

        // Act
        Page<LotMigrationVue> page = lecture().lots(locataire, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(LotMigrationVue::id).containsExactly(recent.id().valeur(), ancien.id().valeur());
        assertThat(page.elements().getFirst()).satisfies(vue -> {
            assertThat(vue.volumes()).isEqualTo(new LotMigrationVue.Volumes(2, 1, 0, 0, 1));
            assertThat(vue.tauxRejet()).isEqualByComparingTo(new BigDecimal("50"));
            assertThat(vue.causes()).isEqualTo(List.of(new LotMigrationVue.CauseVue("integration.unite-inconnue", 1, List.of("B"))));
            assertThat(vue.connecteur()).isEqualTo("CLINIBASE-HULL");
        });
    }
}
