package ca.vinaitsolution.vinamedic.locataire.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.locataire.application.port.EffacementTenant;
import ca.vinaitsolution.vinamedic.locataire.infrastructure.empreinte.adaptateur.EmpreinteAttestationAdaptateur;
import ca.vinaitsolution.vinamedic.locataire.infrastructure.proprietes.ProprietesSauvegardes;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.portabilite.support.TenantExporte;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Fonction {@code locataire.detruire_tenant} (ADR 0017) sur PostgreSQL réel : toutes les lignes du tenant suspendu détruites, ordre
 * des clés étrangères respecté, autre tenant intact (CA-3), historique en ajout seul de la pharmacie compris (ADR 0041) ; tenant
 * actif et absence de portée plateforme refusés.
 */
class EffacementTenantAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private EffacementTenant effacement;

    @Autowired
    private JdbcClient applicatif;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    @Autowired
    private ParametresPharmacieRepository parametres;

    @Test
    void doitDetruireToutesLesLignesDuTenantSuspenduEtEpargnerLesAutres() throws Exception {
        // Arrange
        UUID detruit = UUID.randomUUID();
        UUID epargne = UUID.randomUUID();
        TenantExporte.preparer(mvc, detruit, "DETR85041299");
        TenantExporte.preparer(mvc, epargne, "EPAR85041299");
        suspendre(detruit);

        // Act
        Map<String, Long> decompte = effacement.effacer(new LocataireId(detruit));

        // Assert
        assertThat(decompte).containsEntry("patient.patient", 1L).containsEntry("patient.identifiant_patient", 1L)
                .containsKey("referentiel.type_identifiant").doesNotContainKey("locataire.locataire");
        assertThat(compter("patient.patient", detruit)).isZero();
        assertThat(compter("identite.utilisateur", detruit)).isZero();
        assertThat(compter("patient.patient", epargne)).isEqualTo(1);
        assertThat(proprietaire().sql("SELECT motif_suspension FROM locataire.locataire WHERE locataire_id = :l").param("l", detruit)
                .query(String.class).single()).isEqualTo("Données détruites (MT-09 b)");
    }

    @Test
    void doitDetruireLeReferentielDesAntimicrobiensEtSonHistoriqueEnAjoutSeul() throws Exception {
        // Arrange
        UUID detruit = UUID.randomUUID();
        TenantExporte.preparer(mvc, detruit, "PHAR85041299");
        LocataireId locataire = new LocataireId(detruit);
        antimicrobiens.ajouter(AntimicrobienFabrique.historise(locataire, "DETRUIT"));
        ParametresPharmacie lus = parametres.charger(locataire);
        lus.designer(ParametresPharmacie.Designation.AUCUNE, new Modification(lus.revision().version(), AntimicrobienFabrique.AUTEUR,
                AntimicrobienFabrique.MODIFIE_LE));
        parametres.enregistrer(lus, VersionAgregat.INITIALE);
        suspendre(detruit);

        // Act
        Map<String, Long> decompte = effacement.effacer(locataire);

        // Assert
        assertThat(decompte).containsEntry("pharmacie.antimicrobien", 1L).containsEntry("pharmacie.ddd_reference", 3L)
                .containsEntry("pharmacie.periode_surveillance", 2L).containsEntry("pharmacie.parametres", 1L);
        assertThat(compter("pharmacie.ddd_reference", detruit) + compter("pharmacie.periode_surveillance", detruit)
                + compter("pharmacie.antimicrobien", detruit)).isZero();
    }

    @Test
    void doitRefuserLaDestructionDUnTenantActif() throws Exception {
        // Arrange
        UUID actif = UUID.randomUUID();
        TenantExporte.preparer(mvc, actif, "ACTI85041299");

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> effacement.effacer(new LocataireId(actif)));
    }

    @Test
    void doitRefuserLaDestructionHorsPorteePlateforme() {
        // Arrange
        UUID locataire = UUID.randomUUID();

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> transaction.executeWithoutResult(etat ->
                applicatif.sql("SELECT locataire.detruire_tenant(:l)").param("l", locataire).query().singleRow()));
    }

    @Test
    void doitSignalerUnAlgorithmeDEmpreinteIndisponible() {
        // Arrange
        EmpreinteAttestationAdaptateur inconnu = new EmpreinteAttestationAdaptateur("SHA-999");

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> inconnu.sha256("contenu"));
    }

    @Test
    void doitCalculerLEmpreinteSha256EtRetenirLaRetentionParDefaut() {
        // Act
        String empreinte = new EmpreinteAttestationAdaptateur(EmpreinteAttestationAdaptateur.SHA_256).sha256("abc");

        // Assert
        assertThat(empreinte).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(new ProprietesSauvegardes(null).retention()).isEqualTo(Duration.ofDays(35));
    }

    private static void suspendre(UUID locataire) {
        proprietaire().sql("UPDATE locataire.locataire SET motif_suspension = 'Fin du contrat signé' WHERE locataire_id = :l")
                .param("l", locataire).update();
    }

    private static long compter(String table, UUID locataire) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = :l").param("l", locataire).query(Long.class).single();
    }
}
