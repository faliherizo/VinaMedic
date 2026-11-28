package ca.vinaitsolution.vinamedic.microbiologie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.sql.AntibiogrammeCumuleSql;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plan d'exécution de la requête de l'antibiogramme cumulé (docs/stories/VM-14.md § 7) : sur un petit jeu, l'interdiction des
 * parcours séquentiels révèle les index admissibles ; aucun parcours séquentiel ne doit rester. Le plan est écrit dans
 * {@code target/plan-vm14.txt} pour la fiche ; le plan sur le jeu « volume » se relève au tir JMeter vm14.
 */
class PlanAntibiogrammeCumuleTest extends IntegrationPostgres {

    private static final Path PLAN = Path.of("target", "plan-vm14.txt");
    private final UUID locataire = UUID.randomUUID();

    @Autowired
    private AntibiogrammeRepository antibiogrammes;

    @BeforeEach
    void enregistrerLeJeuDeReference() {
        JeuCumulReference.enregistrer(new LocataireId(locataire), new LocataireId(UUID.randomUUID()), antibiogrammes::ajouter,
                antibiogrammes::ajouterVersion);
    }

    @Test
    void doitLireLesVersionsParIndexSansParcoursSequentiel() throws IOException {
        // Arrange
        JdbcClient session = JdbcClient.create(new SingleConnectionDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword(), true));
        session.sql("SET enable_seqscan = off").update();

        // Act
        List<String> plan = session.sql("EXPLAIN (COSTS OFF) " + AntibiogrammeCumuleSql.COMPTEURS).param("locataire", locataire)
                .param("debut", LocalDateTime.parse("2026-01-01T00:00")).param("fin", LocalDateTime.parse("2026-07-01T00:00"))
                .param("installations", "").param("specimens", "").param("organismes", "").param("exclus", "")
                .param("parUnite", false).param("sejours", "").param("debuts", "").param("fins", "")
                .query(String.class).list();

        // Assert
        Files.write(PLAN, plan);
        assertThat(String.join("\n", plan)).contains("Index").doesNotContain("Seq Scan");
    }
}
