package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.PrescripteursConnus;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PrescripteurVue;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.sql.Types;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Médecins prescripteurs connus (VM-18) sur PostgreSQL réel, rôle applicatif soumis à la RLS ; les administrations sont insérées par
 * le propriétaire en portée « plateforme » (amorçage, ADR 0017), chaque essai dans son tenant.
 */
class PrescripteursConnusAdaptateurTest extends IntegrationPostgres {

    private static final int LIMITE = 10;
    private static final Optional<PrescripteurVue> AUCUN = Optional.empty();

    private final LocataireId tenant = new LocataireId(UUID.randomUUID());
    private final SingleConnectionDataSource connexion = new SingleConnectionDataSource(POSTGRES.getJdbcUrl(),
            POSTGRES.getUsername(), POSTGRES.getPassword(), true);
    private final JdbcClient proprietaire = amorcage(connexion);

    @Autowired
    private PrescripteursConnus prescripteurs;

    @AfterEach
    void fermerLaConnexion() {
        connexion.destroy();
    }

    @Test
    void doitRendreChaquePrescripteurUneFoisSousSonDernierNomDansLOrdreDesIdentifiants() {
        // Arrange
        UUID antimicrobien = antimicrobien(tenant);
        administrer(tenant, antimicrobien, medecin("7654321", null), 1);
        administrer(tenant, antimicrobien, medecin("1234567", "Tremblay, A."), 1);
        administrer(tenant, antimicrobien, medecin("1234567", "Tremblay, Anne"), 2);
        administrer(tenant, antimicrobien, medecin("1234567", null), 3);
        administrer(tenant, antimicrobien, AUCUN, 4);

        // Act
        List<PrescripteurVue> connus = prescripteurs.prescripteurs(tenant, LIMITE);

        // Assert
        assertThat(connus).containsExactly(new PrescripteurVue("1234567", Optional.of("Tremblay, Anne")),
                new PrescripteurVue("7654321", Optional.empty()));
    }

    @Test
    void doitBornerLaListeALaLimite() {
        // Arrange
        UUID antimicrobien = antimicrobien(tenant);
        administrer(tenant, antimicrobien, medecin("A1", null), 1);
        administrer(tenant, antimicrobien, medecin("B2", null), 1);

        // Act
        List<PrescripteurVue> connus = prescripteurs.prescripteurs(tenant, 1);

        // Assert
        assertThat(connus).containsExactly(new PrescripteurVue("A1", Optional.empty()));
    }

    @Test
    void doitTenirLesPrescripteursDUnAutreTenantPourInvisibles() {
        // Arrange
        LocataireId autre = new LocataireId(UUID.randomUUID());
        administrer(autre, antimicrobien(autre), medecin("1234567", "Tremblay, Anne"), 1);

        // Act
        List<PrescripteurVue> connus = prescripteurs.prescripteurs(tenant, LIMITE);

        // Assert
        assertThat(connus).isEmpty();
    }

    private UUID antimicrobien(LocataireId locataire) {
        UUID id = UUID.randomUUID();
        proprietaire.sql("INSERT INTO pharmacie.antimicrobien (locataire_id, id, code, libelle_fr, abreviation, code_atc) "
                        + "VALUES (:locataire, :id, 'VANCO', 'Vancomycine', 'VAN', 'J01XA01')")
                .param("locataire", locataire.valeur()).param("id", id).update();
        return id;
    }

    private static Optional<PrescripteurVue> medecin(String identifiant, String nom) {
        return Optional.of(new PrescripteurVue(identifiant, Optional.ofNullable(nom)));
    }

    /** Administration reçue au jour {@code rang} de juillet 2026 : plus le rang est grand, plus elle est récente. */
    private void administrer(LocataireId locataire, UUID antimicrobien, Optional<PrescripteurVue> prescripteur, int rang) {
        UUID id = UUID.randomUUID();
        LocalDateTime instant = LocalDateTime.of(2026, 7, rang, 8, 0);
        proprietaire.sql("INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, "
                        + "identifiant_source, controle, action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie, "
                        + "administree_le, jour, recue_le, prescripteur_source, prescripteur_nom) VALUES (:locataire, :id, :patient, "
                        + "NULL, 'GX-ESSAI', 'GESPHARX', :source, :source, 'AJOUT', NULL, :antimicrobien, 'VANCO', 1, 'G', 'IV', "
                        + ":instant, :jour, :recue, :prescripteur, :nom)")
                .param("locataire", locataire.valeur()).param("id", id).param("patient", UUID.randomUUID())
                .param("source", id.toString()).param("antimicrobien", antimicrobien).param("instant", instant)
                .param("jour", instant.toLocalDate()).param("recue", instant.plusMinutes(30).atOffset(ZoneOffset.UTC))
                .param("prescripteur", prescripteur.map(PrescripteurVue::identifiant).orElse(null), Types.VARCHAR)
                .param("nom", prescripteur.flatMap(PrescripteurVue::nom).orElse(null), Types.VARCHAR).update();
    }

    /** Connexion unique du propriétaire, en portée « plateforme » pour toute sa durée (amorçage, ADR 0017). */
    private static JdbcClient amorcage(SingleConnectionDataSource connexion) {
        JdbcClient client = JdbcClient.create(connexion);
        client.sql("SELECT set_config('app.portee', 'plateforme', false)").query().singleRow();
        return client;
    }
}
