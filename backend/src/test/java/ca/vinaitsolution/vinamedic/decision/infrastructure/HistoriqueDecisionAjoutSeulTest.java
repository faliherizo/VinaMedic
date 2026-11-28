package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Règles et alertes en ajout seul, vérifiées dans le catalogue PostgreSQL (ADR 0041) : droits du rôle applicatif limités ; hors
 * portée plateforme, même le propriétaire ne réécrit ni ne supprime une version, une décision ou une ligne d'historique.
 */
class HistoriqueDecisionAjoutSeulTest extends IntegrationPostgres {

    private static final String PRIVILEGE = "SELECT has_table_privilege(:role, :table, :privilege)";
    private static final String COLONNE = "SELECT has_column_privilege(:role, :table, :colonne, 'UPDATE')";

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    private RegleDepistage regle() {
        RegleDepistage regle = DecisionFabrique.brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        regles.ajouter(regle);
        return regle;
    }

    @ParameterizedTest(name = "{0} {1} : {2}")
    @CsvSource({"decision.regle,DELETE,false", "decision.version_regle,INSERT,true", "decision.version_regle,DELETE,false",
            "decision.alerte,INSERT,true", "decision.alerte,DELETE,false", "decision.historique_alerte,INSERT,true",
            "decision.historique_alerte,UPDATE,false", "decision.historique_alerte,DELETE,false",
            "decision.historique_alerte,TRUNCATE,false", "decision.usager_suivi,DELETE,false",
            "decision.usager_a_depister,DELETE,true", "decision.usager_a_depister,TRUNCATE,false"})
    void doitLimiterLesDroitsDuRoleApplicatif(String table, String privilege, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(PRIVILEGE).param("role", ROLE_APPLICATION).param("table", table)
                .param("privilege", privilege).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0}.{1} : {2}")
    @CsvSource({"decision.regle,code,false", "decision.regle,version,true", "decision.version_regle,parametres,false",
            "decision.version_regle,statut,true", "decision.alerte,patient_id,false", "decision.alerte,regle_id,false",
            "decision.alerte,etat,true"})
    void doitLimiterLesColonnesModifiables(String table, String colonne, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(COLONNE).param("role", ROLE_APPLICATION).param("table", table)
                .param("colonne", colonne).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "réécriture d'un seuil|UPDATE decision.version_regle SET parametres = '{}'::jsonb WHERE regle_id = :id",
            "décision qui change aussi le contenu|UPDATE decision.version_regle SET statut = 'APPROUVEE', decide_par = 'x', "
                    + "decide_le = now(), effet_du = effet_du + 1 WHERE regle_id = :id",
            "suppression d'une version|DELETE FROM decision.version_regle WHERE regle_id = :id",
            "suppression d'une règle|DELETE FROM decision.regle WHERE id = :id"})
    void doitRefuserAuProprietaireToutReecritureDUneRegle(String cas, String reecriture) {
        // Arrange
        RegleDepistage regle = regle();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql(reecriture).param("id", regle.id().valeur()).update())
                .hasStackTraceContaining("ajout seul");
    }

    @Test
    void doitRefuserAuProprietaireLaReecritureDeLHistoriqueDUneAlerte() {
        // Arrange
        Alerte alerte = DecisionFabrique.alerte(locataire, new PatientRef(UUID.randomUUID()), regle().id());
        alertes.ajouter(alerte);

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("UPDATE decision.historique_alerte SET etat = 'VUE' WHERE alerte_id = :id")
                .param("id", alerte.id().valeur()).update()).hasStackTraceContaining("ajout seul");
    }

    @Test
    void doitAdmettreLaDecisionDUnBrouillonSansChangerSonContenu() {
        // Arrange
        RegleDepistage regle = regle();

        // Act
        int decidees = proprietaire().sql("UPDATE decision.version_regle SET statut = 'APPROUVEE', decide_par = 'approbateur', "
                + "decide_le = now() WHERE regle_id = :id").param("id", regle.id().valeur()).update();

        // Assert
        assertThat(decidees).isEqualTo(1);
    }

    @Test
    void doitAdmettreLaSuppressionEnPorteePlateforme() {
        // Arrange
        RegleDepistage regle = regle();
        DriverManagerDataSource source = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword());
        JdbcClient plateforme = JdbcClient.create(source);

        // Act
        Integer supprimees = new TransactionTemplate(new DataSourceTransactionManager(source)).execute(etat -> {
            plateforme.sql("SELECT set_config('app.portee', 'plateforme', true)").query().singleRow();
            return plateforme.sql("DELETE FROM decision.version_regle WHERE regle_id = :id").param("id", regle.id().valeur()).update();
        });

        // Assert
        assertThat(supprimees).isEqualTo(1);
    }
}
