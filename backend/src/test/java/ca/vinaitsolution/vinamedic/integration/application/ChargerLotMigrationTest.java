package ca.vinaitsolution.vinamedic.integration.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.ChargerLotMigrationCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ChargerLotMigrationGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.JournalMessagesGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RapprochementPatientGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementAdtGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementOruGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.application.requete.ListerLotsMigrationRequete;
import ca.vinaitsolution.vinamedic.integration.application.requete.gestionnaire.ListerLotsMigrationGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.vue.LotMigrationVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurDesactive;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationFabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationMemoire;
import ca.vinaitsolution.vinamedic.integration.doublure.LotsMigrationMemoire;
import ca.vinaitsolution.vinamedic.integration.doublure.PortsVoisinsFixes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lots de migration rejoués dans la réception courante (ST-10, CA-1 à CA-3, ADR 0023). */
class ChargerLotMigrationTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-18T13:00:00Z");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID installation = UUID.randomUUID();
    private final IntegrationMemoire memoire = new IntegrationMemoire();
    private final PortsVoisinsFixes voisins = new PortsVoisinsFixes();
    private final LotsMigrationMemoire lots = new LotsMigrationMemoire();
    private final Connecteur connecteur = IntegrationFabrique.connecteur(locataire, "CLINIBASE-HULL", installation);
    private final RecevoirMessageGestionnaire reception = new RecevoirMessageGestionnaire(memoire,
            new JournalMessagesGestionnaire(memoire, memoire,
                    new JournalMessagesGestionnaire.Outils(UUID::randomUUID, horloge(), evenement -> { })),
            new TraitementMessageGestionnaire(
                    new TraitementAdtGestionnaire(voisins, new RapprochementPatientGestionnaire(voisins), voisins),
                    new TraitementOruGestionnaire(new RapprochementPatientGestionnaire(voisins), voisins, voisins, voisins),
                    new TraitementPharmacieGestionnaire(new RapprochementPatientGestionnaire(voisins), voisins, voisins)), new ParTransaction());
    private final ChargerLotMigrationGestionnaire chargement = new ChargerLotMigrationGestionnaire(memoire, reception, lots,
            new ChargerLotMigrationGestionnaire.Outils(horloge(), UUID::randomUUID));
    private final String lot = String.join("\n", "BHS|^~\\&|CLINIBASE", Hl7Fabrique.adt("A01", "HIST-1").texte(),
            Hl7Fabrique.adt("A01", "HIST-2").unite("XX").visite("V-2").texte(), "MSH|illisible", "BTS|3");

    @BeforeEach
    void configurer() {
        memoire.ajouter(connecteur);
        voisins.unite(installation, "URG");
    }

    private LotMigrationVue charger(String contenu) {
        return chargement.traiter(new ChargerLotMigrationCommande(locataire, "CLINIBASE-HULL", contenu));
    }

    @Test
    void doitRejouerLeLotEtProduireLeRapportDeReconciliation() {
        // Act
        LotMigrationVue rapport = charger(lot);

        // Assert
        assertThat(rapport.volumes()).isEqualTo(new LotMigrationVue.Volumes(3, 1, 0, 0, 2));
        assertThat(rapport.tauxRejet()).isEqualByComparingTo("66.67");
        assertThat(rapport.causes()).containsExactly(new LotMigrationVue.CauseVue("integration.message.illisible", 1, List.of("sans-controle")),
                new LotMigrationVue.CauseVue("integration.unite-inconnue", 1, List.of("HIST-2")));
        assertThat(rapport.chargeLe()).isEqualTo(MAINTENANT);
        assertThat(voisins.admissions()).hasSize(1);
    }

    @Test
    void doitCompterCommeDoublonUnMessageDejaTraiteAuRejeu() {
        // Arrange
        charger(lot);

        // Act
        LotMigrationVue rejeu = charger(lot);

        // Assert
        assertThat(rejeu.volumes().doublons()).isEqualTo(1);
        assertThat(rejeu.volumes().traites()).isZero();
        assertThat(voisins.admissions()).hasSize(1);
        assertThat(new ListerLotsMigrationGestionnaire(lots).traiter(new ListerLotsMigrationRequete(locataire, new Pagination(1, 20)))
                .total()).isEqualTo(2);
    }

    @Test
    void doitRefuserUnLotVideAvantToutTraitement() {
        // Arrange
        ChargerLotMigrationCommande commande = new ChargerLotMigrationCommande(locataire, "CLINIBASE-HULL", "BHS|x\nBTS|0");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> chargement.traiter(commande));
    }

    @Test
    void doitRefuserUnConnecteurInconnu() {
        // Arrange
        ChargerLotMigrationCommande commande = new ChargerLotMigrationCommande(locataire, "INCONNU", lot);

        // Act & Assert
        assertThatExceptionOfType(ConnecteurIntrouvable.class).isThrownBy(() -> chargement.traiter(commande));
    }

    @Test
    void doitRefuserUnConnecteurDesactive() {
        // Arrange
        connecteur.desactiver();
        memoire.mettreAJour(connecteur);
        ChargerLotMigrationCommande commande = new ChargerLotMigrationCommande(locataire, "CLINIBASE-HULL", lot);

        // Act & Assert
        assertThatExceptionOfType(ConnecteurDesactive.class).isThrownBy(() -> chargement.traiter(commande));
    }

    @Test
    void doitTaireLeContenuDansLaTraceDeLaCommande() {
        // Act
        String trace = new ChargerLotMigrationCommande(locataire, "CLINIBASE-HULL", lot).toString();

        // Assert
        assertThat(trace).doesNotContain("Tremblay").contains("***");
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return MAINTENANT;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-18");
            }
        };
    }

    /** Unité de travail comptée : le traitement s'y exécute une fois par message appliqué. */
    private static final class ParTransaction implements UniteDeTravail {

        @Override
        public <T> T executer(Supplier<T> traitement) {
            return traitement.get();
        }
    }
}
