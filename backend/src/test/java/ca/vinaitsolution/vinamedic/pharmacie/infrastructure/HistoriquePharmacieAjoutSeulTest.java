package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Historique en ajout seul, vérifié dans le catalogue PostgreSQL (ADR 0041) : le rôle applicatif ne supprime ni ne modifie une
 * DDD ni une période (hormis la fin d'une période), ni le code d'un antimicrobien ; hors portée plateforme, même le propriétaire
 * ne peut ni effacer, ni tronquer, ni réécrire l'historique, ni y saisir une date antérieure à aujourd'hui ; aucune période ne
 * chevauche une autre. Seule exception (ADR 0057) : une DDD future retirée, une DDD en vigueur corrigée ou une fin future effacée,
 * chacune accompagnée d'une entrée motivée du journal des reprises de la même transaction ; ce journal est lui-même en ajout seul.
 */
class HistoriquePharmacieAjoutSeulTest extends IntegrationPostgres {

    private static final String PRIVILEGE = "SELECT has_table_privilege(:role, :table, :privilege)";

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    @ParameterizedTest(name = "{0} {1} : {2}")
    @CsvSource({"pharmacie.ddd_reference,DELETE,true", "pharmacie.ddd_reference,UPDATE,false",
            "pharmacie.ddd_reference,INSERT,true", "pharmacie.periode_surveillance,DELETE,false",
            "pharmacie.periode_surveillance,INSERT,true", "pharmacie.antimicrobien,DELETE,false",
            "pharmacie.antimicrobien,UPDATE,false", "pharmacie.ddd_reference,TRUNCATE,false",
            "pharmacie.periode_surveillance,TRUNCATE,false",
            "pharmacie.parametres,DELETE,false", "pharmacie.reprise_referentiel,INSERT,true",
            "pharmacie.reprise_referentiel,UPDATE,false", "pharmacie.reprise_referentiel,DELETE,false",
            "pharmacie.reprise_referentiel,TRUNCATE,false"})
    void doitLimiterLeRoleApplicatifALAjoutSurLHistorique(String table, String privilege, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql(PRIVILEGE).param("role", ROLE_APPLICATION).param("table", table)
                .param("privilege", privilege).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "UPDATE de pharmacie.antimicrobien.{0} : {1}")
    @CsvSource({"code,false", "locataire_id,false", "id,false", "libelle_fr,true", "abreviation,true", "code_atc,true",
            "version,true", "modifie_par,true"})
    void doitLimiterLaMiseAJourDUnAntimicrobienAuxColonnesModifiables(String colonne, boolean attendu) {
        // Act
        Boolean accorde = proprietaire().sql("SELECT has_column_privilege(:role, 'pharmacie.antimicrobien', :colonne, 'UPDATE')")
                .param("role", ROLE_APPLICATION).param("colonne", colonne).query(Boolean.class).single();

        // Assert
        assertThat(accorde).isEqualTo(attendu);
    }

    @Test
    void doitNAccorderAuRoleApplicatifQueLaFinDUnePeriodeEnMiseAJour() {
        // Act
        Map<String, Object> colonnes = proprietaire().sql("SELECT has_column_privilege(:role, 'pharmacie.periode_surveillance', "
                + "'fin', 'UPDATE') AS fin, has_column_privilege(:role, 'pharmacie.periode_surveillance', 'debut', 'UPDATE') "
                + "AS debut").param("role", ROLE_APPLICATION).query().singleRow();

        // Assert
        assertThat(colonnes).containsEntry("fin", true).containsEntry("debut", false);
    }

    // Avant-hier plutôt qu'hier : current_date suit le fuseau de la session (UTC), le déclencheur celui de la plateforme.
    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "suppression d'une DDD|DELETE FROM pharmacie.ddd_reference WHERE antimicrobien_id = :id",
            "modification d'une DDD|UPDATE pharmacie.ddd_reference SET quantite = 99 WHERE antimicrobien_id = :id",
            "suppression d'une période|DELETE FROM pharmacie.periode_surveillance WHERE antimicrobien_id = :id",
            "réouverture d'une période close|UPDATE pharmacie.periode_surveillance SET fin = NULL WHERE antimicrobien_id = :id "
                    + "AND fin IS NOT NULL",
            "déplacement d'un début|UPDATE pharmacie.periode_surveillance SET debut = debut - 1 WHERE antimicrobien_id = :id",
            "DDD datée d'avant-hier|INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, voie, effet_du, quantite, unite) "
                    + "SELECT locataire_id, id, 'SC', current_date - 2, 1, 'G' FROM pharmacie.antimicrobien WHERE id = :id",
            "période commencée avant-hier|INSERT INTO pharmacie.periode_surveillance (locataire_id, antimicrobien_id, debut, fin) "
                    + "SELECT locataire_id, id, current_date - 2, current_date + 1 FROM pharmacie.antimicrobien WHERE id = :id",
            "retrait daté d'avant-hier|UPDATE pharmacie.periode_surveillance SET fin = current_date - 2 WHERE antimicrobien_id = :id "
                    + "AND fin IS NULL"})
    void doitRefuserAuProprietaireToutEffacementOuReecritureDeLHistorique(String cas, String reecriture) {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "HIST");
        antimicrobiens.ajouter(antimicrobien);

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(reecriture)
                .param("id", antimicrobien.id().valeur()).update()).havingRootCause().withMessageContaining("historique en ajout seul");
    }

    @ParameterizedTest(name = "TRUNCATE {0}")
    @ValueSource(strings = {"pharmacie.ddd_reference", "pharmacie.periode_surveillance"})
    void doitRefuserAuProprietaireDeTronquerLHistorique(String table) {
        // Arrange
        String troncature = "TRUNCATE " + table;

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> proprietaire().sql(troncature).update())
                .havingRootCause().withMessageContaining("TRUNCATE refusé");
    }

    @Test
    void doitAdmettreEnPorteePlateformeUneSaisieAnterieureAAujourdhui() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "AMORCE");
        antimicrobiens.ajouter(antimicrobien);

        // Act
        int inserees = enPorteePlateforme(base -> base.sql("INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, "
                + "voie, effet_du, quantite, unite) VALUES (:locataire, :id, 'IV', DATE '2019-01-01', 14, 'G')")
                .param("locataire", antimicrobien.locataire().valeur()).param("id", antimicrobien.id().valeur()).update());

        // Assert
        assertThat(inserees).isEqualTo(1);
    }

    @Test
    void doitRefuserDeuxPeriodesQuiSeChevauchentMemeEnPorteePlateforme() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "CHEVAUCHE");
        antimicrobiens.ajouter(antimicrobien);
        String periode = "INSERT INTO pharmacie.periode_surveillance (locataire_id, antimicrobien_id, debut, fin) "
                + "VALUES (:locataire, :id, CAST(:debut AS DATE), CAST(:fin AS DATE))";

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> enPorteePlateforme(base -> {
            base.sql(periode).param("locataire", antimicrobien.locataire().valeur()).param("id", antimicrobien.id().valeur())
                    .param("debut", "2020-01-01").param("fin", "2022-01-01").update();
            return base.sql(periode).param("locataire", antimicrobien.locataire().valeur()).param("id", antimicrobien.id().valeur())
                    .param("debut", "2021-01-01").param("fin", "2023-01-01").update();
        })).havingRootCause().withMessageContaining("periode_surveillance_sans_chevauchement");
    }

    @Test
    void doitPermettreLaReprisePourLaDddDesigneeParLeJournalDeLaMemeTransaction() throws SQLException {
        // Arrange
        Antimicrobien antimicrobien = historise();

        // Act
        int supprimees = enUneTransaction(connexion -> {
            inscrireReprise(connexion, antimicrobien, "ANNULATION_DDD", AntimicrobienFabrique.DDD_REVISEE);
            return executer(connexion, "DELETE FROM pharmacie.ddd_reference WHERE antimicrobien_id = ? AND voie = 'IV' "
                    + "AND effet_du = ?", antimicrobien, AntimicrobienFabrique.DDD_REVISEE);
        });

        // Assert
        assertThat(supprimees).isEqualTo(1);
    }

    @Test
    void doitRefuserLaSuppressionDUneAutreDddQueCelleDuJournal() {
        // Arrange
        Antimicrobien antimicrobien = historise();

        // Act & Assert
        assertThatExceptionOfType(SQLException.class).isThrownBy(() -> enUneTransaction(connexion -> {
            inscrireReprise(connexion, antimicrobien, "ANNULATION_DDD", AntimicrobienFabrique.DDD_REVISEE);
            return executer(connexion, "DELETE FROM pharmacie.ddd_reference WHERE antimicrobien_id = ? AND voie = 'PO' "
                    + "AND effet_du = ?", antimicrobien, AntimicrobienFabrique.DDD_INITIALE);
        })).withMessageContaining("historique en ajout seul");
    }

    @Test
    void doitRefuserLaSuppressionAutoriseeParUneRepriseDUneAutreTransaction() throws SQLException {
        // Arrange
        Antimicrobien antimicrobien = historise();
        enUneTransaction(connexion -> inscrireReprise(connexion, antimicrobien, "ANNULATION_DDD", AntimicrobienFabrique.DDD_REVISEE));

        // Act & Assert
        assertThatExceptionOfType(SQLException.class).isThrownBy(() -> enUneTransaction(connexion -> executer(connexion,
                "DELETE FROM pharmacie.ddd_reference WHERE antimicrobien_id = ? AND voie = 'IV' AND effet_du = ?", antimicrobien,
                AntimicrobienFabrique.DDD_REVISEE))).withMessageContaining("historique en ajout seul");
    }

    @Test
    void doitRefuserDeRouvrirUnePeriodeCloseSansAnnulationDeRetraitDuJournal() {
        // Arrange
        Antimicrobien antimicrobien = historise();

        // Act & Assert
        assertThatExceptionOfType(SQLException.class).isThrownBy(() -> enUneTransaction(connexion -> {
            inscrireReprise(connexion, antimicrobien, "ANNULATION_DDD", AntimicrobienFabrique.DDD_REVISEE);
            return executer(connexion, "UPDATE pharmacie.periode_surveillance SET fin = NULL WHERE antimicrobien_id = ? "
                    + "AND debut = ?", antimicrobien, AntimicrobienFabrique.SURVEILLANCE_CLOSE_DEBUT);
        })).withMessageContaining("historique en ajout seul");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"UPDATE pharmacie.reprise_referentiel SET motif = 'Motif réécrit après coup' WHERE antimicrobien_id = ?",
            "DELETE FROM pharmacie.reprise_referentiel WHERE antimicrobien_id = ?"})
    void doitRefuserAuProprietaireDeReecrireLeJournalDesReprises(String reecriture) throws SQLException {
        // Arrange
        Antimicrobien antimicrobien = historise();
        enUneTransaction(connexion -> inscrireReprise(connexion, antimicrobien, "ANNULATION_DDD", AntimicrobienFabrique.DDD_REVISEE));

        // Act & Assert
        assertThatExceptionOfType(SQLException.class).isThrownBy(() -> enUneTransaction(connexion -> reecrire(connexion, reecriture,
                antimicrobien))).withMessageContaining("journal des reprises en ajout seul");
    }

    private Antimicrobien historise() {
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "REPRISE");
        antimicrobiens.ajouter(antimicrobien);
        return antimicrobien;
    }

    /** Écriture du propriétaire sur une connexion, dans une transaction validée si elle aboutit. */
    private interface Ecriture {
        int executer(Connection connexion) throws SQLException;
    }

    private static int enUneTransaction(Ecriture ecriture) throws SQLException {
        try (Connection connexion = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            connexion.setAutoCommit(false);
            int lignes = ecriture.executer(connexion);
            connexion.commit();
            return lignes;
        }
    }

    private static int inscrireReprise(Connection connexion, Antimicrobien antimicrobien, String nature, LocalDate date)
            throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement("INSERT INTO pharmacie.reprise_referentiel (locataire_id, "
                + "antimicrobien_id, nature, voie, date_effet, quantite_avant, unite_avant, motif, auteur, le) VALUES (?, ?, ?, 'IV', ?, "
                + "12.5, 'G', 'Saisie erronée à reprendre', 'essai', now())")) {
            requete.setObject(1, antimicrobien.locataire().valeur());
            requete.setObject(2, antimicrobien.id().valeur());
            requete.setString(3, nature);
            requete.setObject(4, date);
            return requete.executeUpdate();
        }
    }

    private static int reecrire(Connection connexion, String sql, Antimicrobien antimicrobien) throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setObject(1, antimicrobien.id().valeur());
            return requete.executeUpdate();
        }
    }

    private static int executer(Connection connexion, String sql, Antimicrobien antimicrobien, LocalDate date) throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setObject(1, antimicrobien.id().valeur());
            requete.setObject(2, date);
            return requete.executeUpdate();
        }
    }

    /** Une seule connexion du propriétaire, en portée « plateforme » (amorçage, destruction d'un tenant). */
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
}
