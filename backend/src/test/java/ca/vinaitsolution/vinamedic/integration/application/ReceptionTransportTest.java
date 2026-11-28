package ca.vinaitsolution.vinamedic.integration.application;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ReceptionTransportGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.vue.AccuseVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.RasFabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.ReceptionTransportBanc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Réception par transport sans jeton (ST-15 règles 4 et 5) : chaque issue de la réception de ST-01 devient l'accusé attendu. */
class ReceptionTransportTest {

    private static final String CONNECTEUR = "CLINIBASE-HULL";
    private final ReceptionTransportBanc banc = new ReceptionTransportBanc();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private Connecteur connecteur;

    @BeforeEach
    void configurer() {
        connecteur = banc.connecteur(locataire, CONNECTEUR);
    }

    private AccuseVue recevoir(String contenu) {
        return banc.reception().traiter(new RecevoirMessageCommande(locataire, CONNECTEUR, contenu));
    }

    @Test
    void doitAccepterUnA01AppliqueAvecUnAccuseAA() {
        // Act
        AccuseVue accuse = recevoir(Hl7Fabrique.adt("A01", "MSG-0001").texte());

        // Assert
        assertThat(accuse.code()).isEqualTo("AA");
        assertThat(accuse.contenu()).isEqualTo("MSH|^~\\&|VinaMedic|SQO|CLINIBASE|HULL|20261120150405||ACK^A01^ACK|0f3c2b1a111140008000|P|2.5"
                + "\rMSA|AA|MSG-0001|");
        assertThat(banc.voisins().admissions()).hasSize(1);
    }

    @Test
    void doitAccuserAEUnMessageMisEnExceptionEtLeJournaliser() {
        // Act
        AccuseVue accuse = recevoir(Hl7Fabrique.adt("A01", "MSG-0002").unite("INCONNUE").texte());

        // Assert
        assertThat(accuse.code()).isEqualTo("AE");
        assertThat(accuse.motif()).contains("integration.unite-inconnue");
        assertThat(banc.messages(locataire)).singleElement().satisfies(message -> assertThat(message.reception().motif())
                .contains("integration.unite-inconnue"));
    }

    @Test
    void doitAccuserAEUneAdministrationDUnUsagerInconnu() {
        // Act
        AccuseVue accuse = recevoir(RasFabrique.ras("GX-AE-1").identifiants("INCO12345678^^^RAMQ^JHN").texte());

        // Assert
        assertThat(accuse.code()).isEqualTo("AE");
        assertThat(accuse.motif()).contains("integration.patient.non-rapproche");
    }

    @Test
    void doitAccuserARUneReceptionQuiAttendTropLaTraceDUneConcurrente() {
        // Arrange
        banc.occuperLaReception();

        // Act
        AccuseVue accuse = recevoir(RasFabrique.ras("GX-AR-1").texte());

        // Assert
        assertThat(accuse.code()).isEqualTo("AR");
        assertThat(accuse.motif()).contains("integration.message.reception-occupee");
        assertThat(accuse.contenu()).contains("MSA|AR|GX-AR-1");
        assertThat(banc.messages(locataire)).isEmpty();
    }

    @Test
    void doitAccuserAAUneOrdonnanceSansEffet() {
        // Act
        AccuseVue accuse = recevoir("MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||RDE^O11|GX-AA-1|P|2.5.1");

        // Assert
        assertThat(accuse.code()).isEqualTo("AA");
        assertThat(accuse.contenu()).contains("MSA|AA|GX-AA-1");
    }

    @Test
    void doitAccuserAAUnDoublonDejaTraiteSansLAppliquerDeuxFois() {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "MSG-0003").texte());

        // Act
        AccuseVue accuse = recevoir(Hl7Fabrique.adt("A01", "MSG-0003").texte());

        // Assert
        assertThat(accuse.code()).isEqualTo("AA");
        assertThat(banc.voisins().admissions()).hasSize(1);
    }

    @Test
    void doitRejeterUnTexteIllisibleSansRienJournaliser() {
        // Act
        AccuseVue accuse = recevoir("Bonjour, ceci n'est pas un message HL7");

        // Assert
        assertThat(accuse).isEqualTo(new AccuseVue("AR", Optional.of("integration.message.illisible"), "", accuse.contenu()));
        assertThat(banc.messages(locataire)).isEmpty();
    }

    @Test
    void doitRejeterUnMessagePourUnConnecteurDesactive() {
        // Arrange
        banc.desactiver(connecteur);

        // Act
        AccuseVue accuse = recevoir(Hl7Fabrique.adt("A01", "MSG-0004").texte());

        // Assert
        assertThat(accuse.code()).isEqualTo("AR");
        assertThat(accuse.motif()).contains("integration.connecteur.desactive");
    }

    @Test
    void doitRejeterUnMessagePourUnConnecteurInconnuDuTenant() {
        // Act
        AccuseVue accuse = banc.reception().traiter(new RecevoirMessageCommande(locataire, "AUTRE", Hl7Fabrique.adt("A01", "M").texte()));

        // Assert
        assertThat(accuse.motif()).contains("integration.connecteur.introuvable");
    }

    @Test
    void doitRejeterUnMessagePourUnTenantSuspendu() {
        // Arrange
        banc.suspendre(locataire);

        // Act
        AccuseVue accuse = recevoir(Hl7Fabrique.adt("A01", "MSG-0005").texte());

        // Assert
        assertThat(accuse.motif()).contains(ReceptionTransportGestionnaire.LOCATAIRE_INACTIF);
        assertThat(banc.voisins().admissions()).isEmpty();
    }

    @Test
    void doitRejeterUnMessageQuandLeModuleEstInactifPourLeTenant() {
        // Arrange
        banc.retirerIntegration(locataire);

        // Act
        AccuseVue accuse = recevoir(Hl7Fabrique.adt("A01", "MSG-0006").texte());

        // Assert
        assertThat(accuse.motif()).contains(ReceptionTransportGestionnaire.MODULE_INACTIF);
        assertThat(banc.voisins().admissions()).isEmpty();
    }

    @Test
    void doitRejeterSurDecisionDuTransportEnReprenantLEnTete() {
        // Act
        AccuseVue accuse = banc.reception().rejeter(Hl7Fabrique.adt("A01", "MSG-0007").entete(), ReceptionTransportGestionnaire.TROP_VOLUMINEUX);

        // Assert
        assertThat(accuse.code()).isEqualTo("AR");
        assertThat(accuse.controleRecu()).isEqualTo("MSG-0007");
        assertThat(accuse.contenu()).contains("MSA|AR|MSG-0007|integration.message.trop-volumineux");
    }
}
