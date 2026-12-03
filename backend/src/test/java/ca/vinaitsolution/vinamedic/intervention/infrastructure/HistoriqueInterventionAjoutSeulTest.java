package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Historique des interventions en ajout seul, vérifié dans le catalogue PostgreSQL (ADR 0041, ADR 0052) : droits du rôle applicatif
 * limités ; hors portée plateforme et hors archivage, même le propriétaire ne réécrit ni ne supprime une entrée ou une intervention.
 * Dépôts des notes (VM-13c) : jamais supprimés, seul leur suivi se met à jour.
 */
class HistoriqueInterventionAjoutSeulTest extends IntegrationPostgres {

    private static final String PRIVILEGE = "SELECT has_table_privilege(:role, :table, :privilege)";
    private static final String COLONNE = "SELECT has_column_privilege(:role, :table, :colonne, 'UPDATE')";

    @Autowired
    private InterventionRepository interventions;

    private Intervention enregistree() {
        Intervention intervention = InterventionFabrique.consignee(new LocataireId(UUID.randomUUID()));
        interventions.ajouter(intervention);
        return intervention;
    }

    @ParameterizedTest(name = "{0} {1} : {2}")
    @CsvSource({"intervention.intervention,INSERT,true", "intervention.intervention,DELETE,false",
            "intervention.intervention,TRUNCATE,false", "intervention.entree,INSERT,true", "intervention.entree,UPDATE,false",
            "intervention.entree,DELETE,false", "intervention.entree,TRUNCATE,false", "intervention.depot_note,INSERT,true",
            "intervention.depot_note,DELETE,false", "intervention.depot_note,TRUNCATE,false"})
    void doitLimiterLesDroitsDuRoleApplicatif(String table, String privilege, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(PRIVILEGE).param("role", ROLE_APPLICATION).param("table", table)
                .param("privilege", privilege).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0} : {1}")
    @CsvSource({"patient_id,false", "alerte_id,false", "du,false", "consignee_par,false", "type_code,true", "resultat_code,true",
            "version,true"})
    void doitLimiterLesColonnesModifiablesALaProjection(String colonne, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(COLONNE).param("role", ROLE_APPLICATION).param("table", "intervention.intervention")
                .param("colonne", colonne).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "depot_note.{0} : {1}")
    @CsvSource({"note_id,false", "version_deposee,false", "strategie,false", "cree_le,false", "statut,true", "tentatives,true",
            "motif,true", "controle,true", "traite_le,true"})
    void doitLimiterLesColonnesModifiablesDUnDepotASonSuivi(String colonne, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(COLONNE).param("role", ROLE_APPLICATION).param("table", "intervention.depot_note")
                .param("colonne", colonne).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "réécriture d'une recommandation|UPDATE intervention.entree SET texte = 'autre' WHERE intervention_id = :id",
            "suppression d'une entrée|DELETE FROM intervention.entree WHERE intervention_id = :id",
            "suppression d'une intervention|DELETE FROM intervention.intervention WHERE id = :id"})
    void doitRefuserLaReecritureMemeAuProprietaire(String cas, String requete) {
        // Arrange
        Intervention intervention = enregistree();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql(requete).param("id", intervention.id().valeur()).update())
                .hasStackTraceContaining("ajout seul");
    }

    @Test
    void doitRefuserUneEntreeDateeApresAujourdhui() {
        // Arrange
        Intervention intervention = enregistree();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("INSERT INTO intervention.entree (locataire_id, intervention_id, rang, nature, "
                + "datee, le, par, texte) VALUES (:t, :id, 2, 'SUIVI', CURRENT_DATE + 2, now(), 'x', 'suivi')")
                .param("t", intervention.locataire().valeur()).param("id", intervention.id().valeur()).update())
                .hasMessageContaining("après aujourd");
    }

    @Test
    void doitRefuserLaTroncature() {
        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("TRUNCATE intervention.entree").update()).hasMessageContaining("TRUNCATE");
    }

    @Test
    void doitForcerLaRlsSurChaqueTableDuSchema() {
        // Act
        List<String> sansRlsForcee = proprietaire().sql("SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                + "WHERE n.nspname = 'intervention' AND c.relkind = 'r' AND NOT (c.relrowsecurity AND c.relforcerowsecurity)")
                .query(String.class).list();

        // Assert
        assertThat(sansRlsForcee).isEmpty();
        assertThat(proprietaire().sql("SELECT count(*)::int FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                + "WHERE n.nspname = 'intervention' AND c.relkind = 'r'").query(Integer.class).single()).isEqualTo(8);
    }
}
