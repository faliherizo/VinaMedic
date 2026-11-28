package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.CodeConnecteurDejaUtilise;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des dépôts de l'intégration, exécuté contre la doublure et contre Spring Data JPA / Hibernate (LSP, ADR 0009). */
public interface IntegrationRepositoryContrat {

    ConnecteurRepository connecteurs();

    MessageRepository messages();

    QuarantaineRepository quarantaine();

    /** Unité de travail de l'appelant (VM-04b : la réservation l'exige) ; la doublure n'en a pas besoin. */
    default <T> T enTransaction(Supplier<T> traitement) {
        return traitement.get();
    }

    private MessageEntrant enException(String controle) {
        Connecteur connecteur = connecteurAjoute("GESPHARX-" + controle);
        MessageEntrant message = IntegrationFabrique.message(connecteur, controle, StatutMessage.EXCEPTION);
        messages().enregistrer(message);
        return message;
    }

    @Test
    default void doitReserverLaTraceDUnNouveauMessage() {
        // Arrange
        Connecteur connecteur = connecteurAjoute("GESPHARX-R1");
        MessageEntrant recu = IntegrationFabrique.message(connecteur, "R-1", StatutMessage.RECU);

        // Act
        Optional<MessageEntrant> existante = enTransaction(() -> messages().reserver(recu));

        // Assert
        assertThat(existante).isEmpty();
        assertThat(messages().parControle(connecteur.locataire(), connecteur.id(), "R-1")).get()
                .extracting(message -> message.reception().statut()).isEqualTo(StatutMessage.RECU);
    }

    @Test
    default void doitRendreLaTraceDejaPresenteSansEnReserverUneSeconde() {
        // Arrange
        Connecteur connecteur = connecteurAjoute("GESPHARX-R2");
        MessageEntrant traite = IntegrationFabrique.message(connecteur, "R-2", StatutMessage.TRAITE);
        messages().enregistrer(traite);

        // Act
        Optional<MessageEntrant> existante = enTransaction(() -> messages().reserver(IntegrationFabrique.message(connecteur, "R-2",
                StatutMessage.RECU)));

        // Assert
        assertThat(existante).get().extracting(MessageEntrant::id, message -> message.reception().statut())
                .containsExactly(traite.id(), StatutMessage.TRAITE);
    }

    @Test
    default void doitRelireUneTraceParSonIdentifiantDansSonTenantSeulement() {
        // Arrange
        MessageEntrant message = enException("Q-1");

        // Act
        Optional<MessageEntrant> relu = messages().parId(message.locataire(), message.id());

        // Assert
        assertThat(relu).contains(message);
        assertThat(messages().parId(new LocataireId(UUID.randomUUID()), message.id())).isEmpty();
    }

    @Test
    default void doitConserverLeContenuEnQuarantaineDansSonTenantSeulement() {
        // Arrange
        MessageEntrant message = enException("Q-2");
        quarantaine().conserver(message.locataire(), message.id(), "MSH|^~\\&|GESPHARX\rPID|1||TREJ85041299^^^RAMQ^JHN");

        // Act
        Optional<String> contenu = quarantaine().contenu(message.locataire(), message.id());

        // Assert
        assertThat(contenu).contains("MSH|^~\\&|GESPHARX\rPID|1||TREJ85041299^^^RAMQ^JHN");
        assertThat(quarantaine().contenu(new LocataireId(UUID.randomUUID()), message.id())).isEmpty();
    }

    @Test
    default void doitRemplacerLeContenuConserveDuMemeMessage() {
        // Arrange
        MessageEntrant message = enException("Q-3");
        quarantaine().conserver(message.locataire(), message.id(), "premier");
        quarantaine().conserver(message.locataire(), message.id(), "second");

        // Act
        Optional<String> contenu = quarantaine().contenu(message.locataire(), message.id());

        // Assert
        assertThat(contenu).contains("second");
    }

    @Test
    default void doitRetirerLeContenuConserveSansErreurSIlEstAbsent() {
        // Arrange
        MessageEntrant message = enException("Q-4");
        quarantaine().conserver(message.locataire(), message.id(), "contenu");
        quarantaine().retirer(message.locataire(), message.id());

        // Act
        quarantaine().retirer(message.locataire(), message.id());

        // Assert
        assertThat(quarantaine().contenu(message.locataire(), message.id())).isEmpty();
    }

    @Test
    default void doitRelireUnConnecteurParIdentifiantDansSonTenantSeulement() {
        // Arrange
        Connecteur connecteur = connecteurAjoute("CLINIBASE-HULL");

        // Act
        Optional<Connecteur> autreTenant = connecteurs().charger(new LocataireId(UUID.randomUUID()), connecteur.id());

        // Assert
        assertThat(connecteurs().charger(connecteur.locataire(), connecteur.id())).get().usingRecursiveComparison()
                .isEqualTo(connecteur);
        assertThat(autreTenant).isEmpty();
    }

    @Test
    default void doitRetrouverUnConnecteurParSonCodeDansSonTenantSeulement() {
        // Arrange
        Connecteur connecteur = connecteurAjoute("CLINIBASE-HULL");

        // Act
        Optional<Connecteur> trouve = connecteurs().parCode(connecteur.locataire(), connecteur.definition().code());

        // Assert
        assertThat(trouve).get().extracting(Connecteur::id).isEqualTo(connecteur.id());
        assertThat(connecteurs().parCode(new LocataireId(UUID.randomUUID()), connecteur.definition().code())).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDejaUtiliseDansLeTenant() {
        // Arrange
        Connecteur connecteur = connecteurAjoute("CLINIBASE-HULL");
        Connecteur doublon = IntegrationFabrique.connecteur(connecteur.locataire(), "CLINIBASE-HULL", UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(CodeConnecteurDejaUtilise.class).isThrownBy(() -> connecteurs().ajouter(doublon));
    }

    @Test
    default void doitConserverLaDesactivation() {
        // Arrange
        Connecteur connecteur = connecteurAjoute("CLINIBASE-HULL");
        connecteur.desactiver();

        // Act
        connecteurs().mettreAJour(connecteur);

        // Assert
        assertThat(connecteurs().charger(connecteur.locataire(), connecteur.id())).get()
                .extracting(Connecteur::estActif).isEqualTo(false);
    }

    @Test
    default void doitRelireLaTraceDUnMessageParSonIdentifiantDeControle() {
        // Arrange
        Connecteur connecteur = connecteurAjoute("CLINIBASE-HULL");
        MessageEntrant message = IntegrationFabrique.message(connecteur, "MSG-0001", StatutMessage.EXCEPTION);
        messages().enregistrer(message);

        // Act
        Optional<MessageEntrant> relu = messages().parControle(connecteur.locataire(), connecteur.id(), "MSG-0001");

        // Assert
        assertThat(relu).contains(message);
        assertThat(messages().parControle(new LocataireId(UUID.randomUUID()), connecteur.id(), "MSG-0001")).isEmpty();
    }

    @Test
    default void doitRemplacerLaTraceDuMemeMessage() {
        // Arrange
        Connecteur connecteur = connecteurAjoute("CLINIBASE-HULL");
        MessageEntrant enException = IntegrationFabrique.message(connecteur, "MSG-0001", StatutMessage.EXCEPTION);
        messages().enregistrer(enException);
        MessageEntrant traite = new MessageEntrant(enException.id(), connecteur.locataire(), connecteur.id(),
                new MessageEntrant.Reception("MSG-0001", "A01", StatutMessage.TRAITE, Optional.empty(),
                        IntegrationFabrique.RECU.plusSeconds(60)));

        // Act
        messages().enregistrer(traite);

        // Assert
        assertThat(messages().parControle(connecteur.locataire(), connecteur.id(), "MSG-0001")).contains(traite);
    }

    private Connecteur connecteurAjoute(String code) {
        Connecteur connecteur = IntegrationFabrique.connecteur(new LocataireId(UUID.randomUUID()), code, UUID.randomUUID());
        connecteurs().ajouter(connecteur);
        return connecteur;
    }
}
