package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.identite.application.critere.CriteresJournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.port.AnnuaireLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.ChaineJournalAccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.requete.VerifierJournalAccesRequete;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.VerifierJournalAccesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.VerificationJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.doublure.JournalAccesChaineContrat;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * VM-21 sur PostgreSQL réel (RLS, rôle applicatif) : le journal des accès est une chaîne d'empreintes ; toute retouche, tout retrait
 * au milieu ou en fin est détecté ; la vérification lit un instantané ; la consultation se filtre ; les écritures concurrentes gardent
 * des rangs consécutifs.
 */
class JournalAccesChaineAdaptateurTest extends IntegrationPostgres implements JournalAccesChaineContrat {

    private static final int ECRIVAINS = 8;
    private static final Pagination PREMIERE_PAGE = new Pagination(1, 10);
    private static final ExecutorService EXECUTEUR = Executors.newFixedThreadPool(ECRIVAINS);

    @Autowired
    private JournalAcces journal;
    @Autowired
    private AnnuaireLecture lecture;
    @Autowired
    private VerifierJournalAccesGestionnaire verification;
    @Autowired
    private ChaineJournalAccesLecture chaine;

    @Override
    public JournalAcces journal() {
        return journal;
    }

    @Override
    public ChaineJournalAccesLecture chaine() {
        return chaine;
    }

    private static EvenementAcces evenement(LocataireId locataire, EvenementAcces.Nature nature, String sujet) {
        return new EvenementAcces(locataire, nature, Optional.of(new SujetUtilisateur(sujet)), Optional.empty(), Optional.empty(), "");
    }

    private LocataireId journalDeTrois() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        journal.consigner(evenement(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, "jtremblay"));
        journal.consigner(evenement(locataire, EvenementAcces.Nature.CONNEXION_REUSSIE, "jtremblay"));
        journal.consigner(evenement(locataire, EvenementAcces.Nature.DECONNEXION, "mgagnon"));
        return locataire;
    }

    private static void supprimer(LocataireId locataire, long rang) {
        proprietaire().sql("DELETE FROM identite.journal_acces WHERE locataire_id = :locataire AND rang = :rang")
                .param("locataire", locataire.valeur()).param("rang", rang).update();
    }

    private static JdbcClient roleApplicatif() {
        return JdbcClient.create(new DriverManagerDataSource(POSTGRES.getJdbcUrl(), ROLE_APPLICATION, ROLE_APPLICATION));
    }

    @AfterAll
    static void arreterEcrivains() {
        EXECUTEUR.shutdownNow();
    }

    private VerificationJournalAccesVue verifier(LocataireId locataire) {
        return verification.traiter(new VerifierJournalAccesRequete(locataire));
    }

    @Test
    void doitChainerChaqueEntreeSurLaPrecedente() {
        // Arrange
        LocataireId locataire = journalDeTrois();

        // Act
        List<EntreeJournalAccesVue> entrees = lecture.journal(locataire, CriteresJournalAcces.AUCUN, PREMIERE_PAGE).elements();

        // Assert
        List<EntreeJournalAccesVue.Chainage> chainages = entrees.reversed().stream().map(entree -> entree.chainage().orElseThrow()).toList();
        assertThat(chainages).extracting(EntreeJournalAccesVue.Chainage::rang).containsExactly(1L, 2L, 3L);
        assertThat(chainages.getFirst().precedente()).isEqualTo("0".repeat(64));
        assertThat(chainages.get(1).precedente()).isEqualTo(chainages.getFirst().empreinte());
        assertThat(chainages.get(2).precedente()).isEqualTo(chainages.get(1).empreinte());
        assertThat(chainages.getFirst().empreinte()).hasSize(64);
    }

    @Test
    void doitDeclarerIntegreUneChaineIntacte() {
        // Arrange
        LocataireId locataire = journalDeTrois();

        // Act
        VerificationJournalAccesVue resultat = verifier(locataire);

        // Assert
        assertThat(resultat).isEqualTo(new VerificationJournalAccesVue(true, 3, Optional.empty()));
    }

    @Test
    void doitDeclarerIntegreUnJournalVide() {
        // Act
        VerificationJournalAccesVue resultat = verifier(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(resultat).isEqualTo(new VerificationJournalAccesVue(true, 0, Optional.empty()));
    }

    @Test
    void doitDetecterUneEntreeRetoucheeParLeProprietaireDuSchema() {
        // Arrange
        LocataireId locataire = journalDeTrois();
        proprietaire().sql("UPDATE identite.journal_acces SET sujet = 'autre' WHERE locataire_id = :locataire AND rang = 2")
                .param("locataire", locataire.valeur()).update();

        // Act
        VerificationJournalAccesVue resultat = verifier(locataire);

        // Assert
        assertThat(resultat.estIntegre()).isFalse();
        assertThat(resultat.premierRangAltere()).contains(2L);
    }

    @Test
    void doitDetecterUneEntreeRetireeAuMilieu() {
        // Arrange
        LocataireId locataire = journalDeTrois();
        supprimer(locataire, 2);

        // Act
        VerificationJournalAccesVue resultat = verifier(locataire);

        // Assert
        assertThat(resultat.premierRangAltere()).contains(2L);
    }

    @Test
    void doitDetecterUneEntreeRetireeEnFinParLaTeteEnAvance() {
        // Arrange
        LocataireId locataire = journalDeTrois();
        supprimer(locataire, 3);

        // Act
        VerificationJournalAccesVue resultat = verifier(locataire);

        // Assert
        assertThat(resultat).isEqualTo(new VerificationJournalAccesVue(false, 2, Optional.of(3L)));
    }

    @Test
    void doitPartirDuPlusAncienMaillonConserveApresRetention() {
        // Arrange
        LocataireId locataire = journalDeTrois();
        supprimer(locataire, 1);

        // Act
        VerificationJournalAccesVue resultat = verifier(locataire);

        // Assert
        assertThat(resultat).isEqualTo(new VerificationJournalAccesVue(true, 2, Optional.empty()));
    }

    @Test
    void doitGarderDesRangsConsecutifsSousEcrituresConcurrentes() throws InterruptedException {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<?>> ecritures = IntStream.range(0, ECRIVAINS).<Future<?>>mapToObj(rang -> EXECUTEUR.submit(() -> {
            depart.await();
            journal.consigner(evenement(locataire, EvenementAcces.Nature.CONNEXION_REUSSIE, "u" + rang));
            return null;
        })).toList();

        // Act
        depart.countDown();

        // Assert
        assertThat(ecritures).allSatisfy(ecriture -> assertThat(ecriture).succeedsWithin(Duration.ofSeconds(30)));
        assertThat(verifier(locataire)).isEqualTo(new VerificationJournalAccesVue(true, ECRIVAINS, Optional.empty()));
    }

    @Test
    void doitVerifierDansUnInstantaneQuUnRetraitConcurrentNeModifiePas() {
        // Arrange
        LocataireId locataire = journalDeTrois();

        // Act
        List<EntreeJournalAccesVue> tranche = chaine.parcourir(locataire, instantane -> {
            instantane.tete();
            supprimer(locataire, 2);
            return instantane.tranche(0, 3);
        });

        // Assert
        assertThat(tranche).extracting(entree -> entree.chainage().orElseThrow().rang()).containsExactly(1L, 2L, 3L);
    }

    @Test
    void doitFiltrerParNatures() {
        // Arrange
        LocataireId locataire = journalDeTrois();
        var criteres = new CriteresJournalAcces(Set.of(EvenementAcces.Nature.CONNEXION_REFUSEE, EvenementAcces.Nature.DECONNEXION),
                Optional.empty(), Optional.empty());

        // Act
        Page<EntreeJournalAccesVue> page = lecture.journal(locataire, criteres, PREMIERE_PAGE);

        // Assert
        assertThat(page.elements()).extracting(entree -> entree.contenu().nature()).containsExactly("DECONNEXION", "CONNEXION_REFUSEE");
    }

    @Test
    void doitFiltrerParSujet() {
        // Arrange
        LocataireId locataire = journalDeTrois();
        var criteres = new CriteresJournalAcces(Set.of(), Optional.of("jtremblay"), Optional.empty());

        // Act
        Page<EntreeJournalAccesVue> page = lecture.journal(locataire, criteres, PREMIERE_PAGE);

        // Assert
        assertThat(page.elements()).extracting(entree -> entree.contenu().nature()).containsExactly("CONNEXION_REUSSIE", "CONNEXION_REFUSEE");
    }

    @Test
    void doitFiltrerParPeriodeSemiOuverte() {
        // Arrange
        LocataireId locataire = journalDeTrois();
        List<EntreeJournalAccesVue> toutes = lecture.journal(locataire, CriteresJournalAcces.AUCUN, PREMIERE_PAGE).elements();
        var criteres = new CriteresJournalAcces(Set.of(), Optional.empty(),
                Optional.of(new CriteresJournalAcces.Periode(toutes.get(1).horodatage(), toutes.getFirst().horodatage())));

        // Act
        Page<EntreeJournalAccesVue> page = lecture.journal(locataire, criteres, PREMIERE_PAGE);

        // Assert
        assertThat(page.elements()).extracting(entree -> entree.contenu().nature()).containsExactly("CONNEXION_REUSSIE");
    }

    @Test
    void doitInterdireAuRoleApplicatifDeModifierUneEntree() {
        // Arrange
        JdbcClient base = roleApplicatif();

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> base.sql("UPDATE identite.journal_acces SET empreinte = 'x'").update());
    }

    @Test
    void doitInterdireAuRoleApplicatifDeSupprimerUneEntree() {
        // Arrange
        JdbcClient base = roleApplicatif();

        // Act & Assert
        assertThatExceptionOfType(DataAccessException.class).isThrownBy(() -> base.sql("DELETE FROM identite.journal_acces").update());
    }
}
