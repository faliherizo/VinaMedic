package ca.vinaitsolution.vinamedic.microbiologie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.UUID;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Antibiogrammes en ajout seul, vérifiés dans le catalogue PostgreSQL (ADR 0043) : le rôle applicatif n'a que SELECT et INSERT ;
 * hors portée plateforme, même le propriétaire ne modifie, ne supprime ni ne tronque une ligne ; la portée plateforme (destruction
 * d'un tenant, ADR 0017) peut supprimer.
 */
class HistoriqueMicrobiologieAjoutSeulTest extends IntegrationPostgres {

    private static final String PRIVILEGE = "SELECT has_table_privilege(:role, :table, :privilege)";

    @Autowired
    private AntibiogrammeRepository antibiogrammes;

    @ParameterizedTest(name = "{0} {1} : {2}")
    @CsvSource({"microbiologie.antibiogramme,INSERT,true", "microbiologie.antibiogramme,UPDATE,false",
            "microbiologie.antibiogramme,DELETE,false", "microbiologie.version_antibiogramme,INSERT,true",
            "microbiologie.version_antibiogramme,UPDATE,false", "microbiologie.version_antibiogramme,DELETE,false",
            "microbiologie.sensibilite,INSERT,true", "microbiologie.sensibilite,UPDATE,false",
            "microbiologie.sensibilite,DELETE,false", "microbiologie.sensibilite,TRUNCATE,false"})
    void doitLimiterLeRoleApplicatifALAjout(String table, String privilege, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(PRIVILEGE).param("role", ROLE_APPLICATION).param("table", table)
                .param("privilege", privilege).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "réécriture d'une interprétation|UPDATE microbiologie.sensibilite SET interpretation = 'R' WHERE antibiogramme_id = :id",
            "suppression d'une ligne|DELETE FROM microbiologie.sensibilite WHERE antibiogramme_id = :id",
            "réécriture d'un statut|UPDATE microbiologie.version_antibiogramme SET statut = 'FINAL' WHERE antibiogramme_id = :id",
            "suppression d'une version|DELETE FROM microbiologie.version_antibiogramme WHERE antibiogramme_id = :id",
            "changement d'usager|UPDATE microbiologie.antibiogramme SET patient_id = gen_random_uuid() WHERE id = :id"})
    void doitRefuserAuProprietaireTouteReecriture(String cas, String reecriture) {
        // Arrange
        Antibiogramme antibiogramme = enregistre();

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(reecriture)
                .param("id", antibiogramme.id().valeur()).update()).havingRootCause().withMessageContaining("ajout seul");
    }

    @ParameterizedTest(name = "TRUNCATE {0}")
    @ValueSource(strings = {"microbiologie.sensibilite", "microbiologie.version_antibiogramme", "microbiologie.antibiogramme"})
    void doitRefuserAuProprietaireDeTronquer(String table) {
        // Arrange
        String troncature = "TRUNCATE " + table + " CASCADE";

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(troncature).update())
                .havingRootCause().withMessageContaining("TRUNCATE refusé");
    }

    @Test
    void doitAdmettreLaSuppressionEnPorteePlateforme() {
        // Arrange
        Antibiogramme antibiogramme = enregistre();

        // Act
        int supprimees = enPorteePlateforme(base -> base.sql("DELETE FROM microbiologie.sensibilite WHERE antibiogramme_id = :id")
                .param("id", antibiogramme.id().valeur()).update());

        // Assert
        assertThat(supprimees).isEqualTo(1);
    }

    /** Une seule connexion du propriétaire, en portée « plateforme » (destruction d'un tenant). */
    private static int enPorteePlateforme(Function<JdbcClient, Integer> ecriture) {
        SingleConnectionDataSource connexion = new SingleConnectionDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword(), true);
        try {
            JdbcClient base = JdbcClient.create(connexion);
            base.sql("SELECT set_config('app.portee', 'plateforme', false)").query(String.class).single();
            return ecriture.apply(base);
        } finally {
            connexion.destroy();
        }
    }

    private Antibiogramme enregistre() {
        Antibiogramme antibiogramme = AntibiogrammeFabrique.antibiogramme(new LocataireId(UUID.randomUUID()), UUID.randomUUID(),
                AntibiogrammeFabrique.PRELEVEMENT);
        antibiogrammes.ajouter(antibiogramme);
        return antibiogramme;
    }
}
