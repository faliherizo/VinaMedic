package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DeposerNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.doublure.DepotsMemoire;
import ca.vinaitsolution.vinamedic.intervention.doublure.NotesMemoire;
import ca.vinaitsolution.vinamedic.intervention.doublure.VoisinsIntervention;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.config.ConfigurationPlanificationDepots;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.planification.adaptateur.DepotsPlanifiesAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesDepotsNotes;
import ca.vinaitsolution.vinamedic.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import ca.vinaitsolution.vinamedic.support.JournalCapture;
import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Envoi planifié des dépôts (VM-13c, ADR 0060) : un passage par tenant actif, chacun dans sa transaction, toutes pages du registre ;
 * un tenant en échec est journalisé avec son tenant et n'arrête pas les suivants ; cadence configurée.
 */
class DepotsPlanifiesTest {

    private final NotesMemoire notes = new NotesMemoire();
    private final List<LocataireId> lus = new ArrayList<>();
    private final TransactionsComptees transactions = new TransactionsComptees();
    private final DeposerNotesGestionnaire depot = new DeposerNotesGestionnaire(new DepotsMemoire() {
        @Override
        public List<DepotNote> aEnvoyer(LocataireId locataire, int limite) {
            lus.add(locataire);
            return super.aEnvoyer(locataire, limite);
        }
    }, new EcrituresNotes(notes, new VoisinsIntervention.Publications(), new HorlogeReglable(Instant.EPOCH), new VoisinsIntervention.Unite()),
            new DeposerNotesGestionnaire.Envoi(notes, (destination, document) -> EnvoiDossierUsager.Accuse.accepte("A"), null, null));

    /** Gestionnaire de transactions qui compte les validations. */
    private static final class TransactionsComptees implements PlatformTransactionManager {

        private int validees;

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            validees++;
        }

        @Override
        public void rollback(TransactionStatus status) {
            validees--;
        }
    }

    /** Gestionnaire de transactions dont la base est indisponible. */
    private static final class BaseIndisponible implements PlatformTransactionManager {

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            throw new DataAccessResourceFailureException("base indisponible");
        }

        @Override
        public void commit(TransactionStatus status) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void rollback(TransactionStatus status) {
            throw new UnsupportedOperationException();
        }
    }

    private static RepertoireLocatairesActifs registre(List<String> premierePage, List<String> secondePage) {
        return pagination -> new Page<>(pagination.page() == 1 ? premierePage : secondePage, pagination.page(), Pagination.TAILLE_MAXIMALE,
                premierePage.size() + (long) secondePage.size() + (secondePage.isEmpty() ? 0 : Pagination.TAILLE_MAXIMALE));
    }

    @Test
    void doitServirChaqueTenantActifDeToutesLesPagesDansSaTransaction() {
        // Arrange
        LocataireId premier = new LocataireId(UUID.randomUUID());
        LocataireId second = new LocataireId(UUID.randomUUID());
        DepotsPlanifiesAdaptateur planifies = new DepotsPlanifiesAdaptateur(registre(List.of(premier.valeur().toString()),
                List.of(second.valeur().toString())), depot, new TransactionTemplate(transactions));

        // Act
        planifies.deposer();

        // Assert
        assertThat(lus).containsExactly(premier, second);
        assertThat(transactions.validees).isEqualTo(2);
    }

    @Test
    void doitServirLesTenantsSuivantsApresUnEchecImprevuEtLeJournaliserAvecSonTenant() {
        // Arrange
        LocataireId second = new LocataireId(UUID.randomUUID());
        DepotsPlanifiesAdaptateur planifies = new DepotsPlanifiesAdaptateur(registre(List.of("pas-un-identifiant", second.valeur().toString()),
                List.of()), depot, new TransactionTemplate(transactions));
        JournalCapture capture = JournalCapture.de(DepotsPlanifiesAdaptateur.class);

        // Act
        planifies.deposer();

        // Assert
        capture.close();
        assertThat(lus).containsExactly(second);
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.ERROR);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Dépôts en échec pour ce tenant");
            assertThat(ligne.getMDCPropertyMap()).containsEntry(ContexteJournal.LOCATAIRE, "pas-un-identifiant");
        });
    }

    @Test
    void doitJournaliserEnAvertissementUneBaseIndisponible() {
        // Arrange
        DepotsPlanifiesAdaptateur planifies = new DepotsPlanifiesAdaptateur(registre(List.of(UUID.randomUUID().toString()), List.of()), depot,
                new TransactionTemplate(new BaseIndisponible()));
        JournalCapture capture = JournalCapture.de(DepotsPlanifiesAdaptateur.class);

        // Act
        planifies.deposer();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Dépôts interrompus pour ce tenant : DataAccessResourceFailureException");
        });
    }

    @Test
    void doitPlanifierLEnvoiALaCadenceConfiguree() {
        // Arrange
        ConfigurationPlanificationDepots configuration = new ConfigurationPlanificationDepots(registre(List.of(), List.of()), depot,
                transactions, new ProprietesDepotsNotes(List.of(), null, null, 0, Duration.ofSeconds(30)));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getFixedDelayTaskList()).singleElement()
                .satisfies(tache -> assertThat(tache.getIntervalDuration()).isEqualTo(Duration.ofSeconds(30)));
        assertThat(configuration.depotsPlanifies()).isNotNull();
    }
}
