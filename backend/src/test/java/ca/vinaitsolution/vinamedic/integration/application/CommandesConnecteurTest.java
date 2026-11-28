package ca.vinaitsolution.vinamedic.integration.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.ChangerEtatConnecteurCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.CreerConnecteurCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ChangerEtatConnecteurGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.CreerConnecteurGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.port.IntegrationLecture;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerConnecteursRequete;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerExceptionsRequete;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerConnecteursGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerExceptionsGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinamedic.integration.application.vue.MessageVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationMemoire;
import ca.vinaitsolution.vinamedic.integration.doublure.PortsVoisinsFixes;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Création, désactivation et réactivation des connecteurs ; lectures de UI-29 et UI-23 (ST-01, règles 1 et 6). */
class CommandesConnecteurTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID installation = UUID.randomUUID();
    private final UUID identifiant = UUID.randomUUID();
    private final IntegrationMemoire memoire = new IntegrationMemoire();
    private final PortsVoisinsFixes voisins = new PortsVoisinsFixes();
    private final CreerConnecteurGestionnaire creation = new CreerConnecteurGestionnaire(memoire, voisins, voisins,
            () -> identifiant);
    private final ChangerEtatConnecteurGestionnaire etat = new ChangerEtatConnecteurGestionnaire(memoire);

    @BeforeEach
    void configurerLesTypesDuTenant() {
        voisins.type("DOSSIER", true);
        voisins.type("NAM", true);
        voisins.type("NAS", false);
    }

    @Test
    void doitCreerUnConnecteurActifPourUneInstallationActive() {
        // Arrange
        voisins.installation(installation, true);

        // Act
        ConnecteurId id = creation.traiter(commande("CLINIBASE-HULL", Optional.of(installation), Optional.of("NAM")));

        // Assert
        assertThat(id.valeur()).isEqualTo(identifiant);
        assertThat(memoire.charger(locataire, id)).get().satisfies(connecteur -> {
            assertThat(connecteur.estActif()).isTrue();
            assertThat(connecteur.definition().nom().valeur()).isEqualTo("Clinibase Hull");
            assertThat(connecteur.parametres().installation()).isEqualTo(installation);
            assertThat(connecteur.parametres().typeProvincial()).contains("NAM");
        });
    }

    @Test
    void doitRefuserUneInstallationFermee() {
        // Arrange
        voisins.installation(installation, false);
        CreerConnecteurCommande commande = commande("CLINIBASE-HULL", Optional.of(installation), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("installationId", "integration.connecteur.installation-inconnue"));
    }

    @Test
    void doitRapporterToutesLesErreursEnUneFois() {
        // Arrange
        CreerConnecteurCommande commande = new CreerConnecteurCommande(locataire, "minuscules", "C", new CreerConnecteurCommande
                .Configuration("CLINIBASE", Optional.empty(), "DOSSIER", Optional.empty()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .extracting("champ").containsExactly("code", "nom", "installationId");
    }

    @Test
    void doitValiderLesParametresDUneInstallationActive() {
        // Arrange
        voisins.installation(installation, true);
        CreerConnecteurCommande commande = new CreerConnecteurCommande(locataire, "CLINIBASE-HULL", "Clinibase Hull",
                new CreerConnecteurCommande.Configuration("clinibase", Optional.of(installation), "DOSSIER",
                        Optional.empty()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("systemeSource", "integration.connecteur.systeme-invalide"));
    }

    @Test
    void doitRefuserDesTypesDIdentifiantInconnusOuInactifsDuTenant() {
        // Arrange
        voisins.installation(installation, true);
        CreerConnecteurCommande commande = new CreerConnecteurCommande(locataire, "CLINIBASE-HULL", "Clinibase Hull",
                new CreerConnecteurCommande.Configuration("CLINIBASE", Optional.of(installation), "MRN", Optional.of("NAS")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST).containsExactly(
                        new ErreurChamp("typeDossier", "integration.connecteur.type-inconnu"),
                        new ErreurChamp("typeProvincial", "integration.connecteur.type-inconnu"));
    }

    @Test
    void doitAccepterUnConnecteurSansTypeProvincial() {
        // Arrange
        voisins.installation(installation, true);

        // Act
        ConnecteurId id = creation.traiter(commande("CLINIBASE-HULL", Optional.of(installation), Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(connecteur -> connecteur.parametres().typeProvincial())
                .isEqualTo(Optional.empty());
    }

    @Test
    void doitDesactiverUnConnecteur() {
        // Arrange
        ConnecteurId id = connecteurCree();

        // Act
        etat.traiter(new ChangerEtatConnecteurCommande(locataire, id, false));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(Connecteur::estActif).isEqualTo(false);
    }

    @Test
    void doitReactiverUnConnecteurDesactive() {
        // Arrange
        ConnecteurId id = connecteurCree();
        etat.traiter(new ChangerEtatConnecteurCommande(locataire, id, false));

        // Act
        etat.traiter(new ChangerEtatConnecteurCommande(locataire, id, true));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(Connecteur::estActif).isEqualTo(true);
    }

    @Test
    void doitRefuserUnConnecteurDUnAutreTenant() {
        // Arrange
        ChangerEtatConnecteurCommande commande = new ChangerEtatConnecteurCommande(new LocataireId(UUID.randomUUID()),
                connecteurCree(), false);

        // Act & Assert
        assertThatExceptionOfType(ConnecteurIntrouvable.class).isThrownBy(() -> etat.traiter(commande));
    }

    @Test
    void doitListerLesConnecteursDuTenant() {
        // Arrange
        ConnecteurVue vue = new ConnecteurVue(identifiant, "C1", "Clinibase", "CLINIBASE", installation, "DOSSIER",
                Optional.empty(), true);
        ListerConnecteursGestionnaire liste = new ListerConnecteursGestionnaire(lecture(List.of(vue)));

        // Act
        List<ConnecteurVue> connecteurs = liste.traiter(new ListerConnecteursRequete(locataire));

        // Assert
        assertThat(connecteurs).containsExactly(vue);
    }

    @Test
    void doitListerLesMessagesEnException() {
        // Arrange
        MessageVue vue = new MessageVue(UUID.randomUUID(), identifiant, "M1", "A01", "EXCEPTION",
                Optional.of("integration.unite-inconnue"), Instant.EPOCH, false);
        ListerExceptionsGestionnaire liste = new ListerExceptionsGestionnaire(lecture(List.of()).avecExceptions(vue));

        // Act
        Page<MessageVue> page = liste.traiter(new ListerExceptionsRequete(locataire, new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).containsExactly(vue);
    }

    private ConnecteurId connecteurCree() {
        voisins.installation(installation, true);
        return creation.traiter(commande("CLINIBASE-HULL", Optional.of(installation), Optional.empty()));
    }

    private CreerConnecteurCommande commande(String code, Optional<UUID> installationId, Optional<String> provincial) {
        return new CreerConnecteurCommande(locataire, code, "  Clinibase Hull ", new CreerConnecteurCommande.Configuration(
                "CLINIBASE", installationId, "DOSSIER", provincial));
    }

    private static Lecture lecture(List<ConnecteurVue> connecteurs) {
        return new Lecture(connecteurs, List.of());
    }

    private record Lecture(List<ConnecteurVue> lus, List<MessageVue> exceptionsLues) implements IntegrationLecture {

        Lecture avecExceptions(MessageVue... vues) {
            return new Lecture(lus, List.of(vues));
        }

        @Override
        public List<ConnecteurVue> connecteurs(LocataireId locataire) {
            return lus;
        }

        @Override
        public Page<MessageVue> exceptions(LocataireId locataire, Pagination pagination) {
            return new Page<>(exceptionsLues, pagination.page(), pagination.taille(), exceptionsLues.size());
        }
    }
}
