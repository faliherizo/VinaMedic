package ca.vinaitsolution.vinamedic.integration.application;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.integration.domaine.evenement.MessageEnException;
import ca.vinaitsolution.vinamedic.integration.domaine.evenement.MessageRejoue;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.RejeuNonJournalise;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.RejouerMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.JournalMessagesGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RapprochementPatientGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RejouerMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementAdtGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementOruGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurDesactive;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.MessageIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.MessageNonRejouable;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationFabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationMemoire;
import ca.vinaitsolution.vinamedic.integration.doublure.PortsVoisinsFixes;
import ca.vinaitsolution.vinamedic.integration.doublure.RasFabrique;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourRefVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AdministrationRefusee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Réception des messages de pharmacie (VM-04 ; CA-1, CA-2, CA-4, CA-5, CA-7) avec des doublures des ports voisins : RAS^O17 remis
 * dose par dose à la pharmacie, RDE et RDS sans effet, quarantaine du contenu et rejeu après correction.
 */
class RecevoirAdministrationRasTest {

    private static final LocalDateTime ADMINISTREE_LE = LocalDateTime.parse("2026-11-27T08:00");
    private static final Acteur ACTEUR = new Acteur("admin-interfaces");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID installation = UUID.randomUUID();
    private final String usager = UUID.randomUUID().toString();
    private final IntegrationMemoire memoire = new IntegrationMemoire();
    private final PortsVoisinsFixes voisins = new PortsVoisinsFixes();
    private final Connecteur connecteur = IntegrationFabrique.connecteur(locataire, "GESPHARX-HULL", installation);
    private final RapprochementPatientGestionnaire rapprochement = new RapprochementPatientGestionnaire(voisins);
    private final RecevoirMessageGestionnaire reception = new RecevoirMessageGestionnaire(memoire,
            new JournalMessagesGestionnaire(memoire, memoire,
                    new JournalMessagesGestionnaire.Outils(UUID::randomUUID, horloge(), this::publier)),
            new TraitementMessageGestionnaire(new TraitementAdtGestionnaire(voisins, rapprochement, voisins),
                    new TraitementOruGestionnaire(rapprochement, voisins, voisins, voisins),
                    new TraitementPharmacieGestionnaire(rapprochement, voisins, voisins)), memoire);
    private final RejouerMessageGestionnaire rejeu = new RejouerMessageGestionnaire(memoire, memoire, memoire, reception);

    private final List<MessageEnException> annonces = new ArrayList<>();
    private Optional<RuntimeException> erreurDuJournal = Optional.empty();

    /** Publication synchrone : annonces observées ; le journal de configuration lève l'erreur que l'essai lui donne. */
    private void publier(EvenementDomaine evenement) {
        if (evenement instanceof MessageEnException annonce) {
            annonces.add(annonce);
        }
        if (evenement instanceof MessageRejoue) {
            erreurDuJournal.ifPresent(erreur -> {
                throw erreur;
            });
        }
    }

    static Stream<RuntimeException> refusDuJournal() {
        return Stream.of(new IllegalArgumentException("acteur invalide"), new RegleMetierViolee("audit.contenu-trop-volumineux"));
    }

    @BeforeEach
    void configurer() {
        memoire.ajouter(connecteur);
        voisins.patient("NAM", "TREJ85041299", usager);
    }

    @Test
    void doitRemettreChaqueDoseALaPharmacieEnCodesDeLaSource() {
        // Act
        ReceptionVue vue = recevoir(RasFabrique.ras("GX-1").texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("TRAITE", Optional.empty(), false));
        assertThat(voisins.administrations()).containsExactly(new AdministrationRecueVue(usager, Optional.empty(),
                new AdministrationRecueVue.Source("GESPHARX-HULL", "CLINIBASE", "EXE-77-1", "GX-1"), "AJOUT", true,
                new AdministrationRecueVue.Dose("GX-PIPTAZ45", new BigDecimal("4.5"), "g", "IV"), ADMINISTREE_LE,
                Optional.of("Q8H"), Optional.of("ORD-77"), Optional.empty()));
        assertThat(voisins.inscrits()).isEmpty();
    }

    @ParameterizedTest(name = "RXA-20 « {0} », RXA-21 « {1} » → {2}, administrée : {3}")
    @CsvSource({"CP,A,AJOUT,true", "'','',AJOUT,true", "PA,U,REMPLACEMENT,true", "RE,D,ANNULATION,false",
            "NA,A,AJOUT,false"})
    void doitTraduireLesTablesHl7DuStatutEtDeLAction(String statut, String action, String attendue, boolean estAdministree) {
        // Act
        recevoir(RasFabrique.ras("GX-2").statut(statut).action(action).texte());

        // Assert
        assertThat(voisins.administrations()).extracting(AdministrationRecueVue::action, AdministrationRecueVue::estAdministree)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(attendue, estAdministree));
    }

    @ParameterizedTest(name = "RXA-20 « {0} », RXA-21 « {1} » → {2}")
    @CsvSource({"XX,A,integration.pharmacie.statut-non-pris-en-charge", "CP,Z,integration.pharmacie.action-non-prise-en-charge"})
    void doitMettreEnExceptionUneValeurDeTableNonPriseEnCharge(String statut, String action, String motif) {
        // Act
        ReceptionVue vue = recevoir(RasFabrique.ras("GX-3").statut(statut).action(action).texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("EXCEPTION", Optional.of(motif), false));
        assertThat(voisins.administrations()).isEmpty();
    }

    @Test
    void doitMettreEnQuarantaineSansConserverLeContenuUnRasAuquelManqueUnSegment() {
        // Arrange
        String incomplet = "MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||RAS^O17|GX-20|P|2.5.1\r"
                + "PID|1||TREJ85041299^^^RAMQ^JHN||Tremblay^Jeanne";

        // Act
        ReceptionVue vue = recevoir(incomplet);

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("EXCEPTION", Optional.of("integration.message.segment-obligatoire-absent"), false));
        assertThat(memoire.contenu(locataire, trace("GX-20").id())).isEmpty();
    }

    @Test
    void doitMettreEnQuarantaineSansConserverLeContenuUnRasAIdentifiantSourceInvalide() {
        // Arrange
        String invalide = RasFabrique.ras("GX-21").texte().replace("RXA|0|1|", "RXA|0|A|");

        // Act
        ReceptionVue vue = recevoir(invalide);

        // Assert
        assertThat(vue.motif()).contains("integration.pharmacie.identifiant-source-invalide");
        assertThat(memoire.contenu(locataire, trace("GX-21").id())).isEmpty();
        assertThat(voisins.administrations()).isEmpty();
    }

    @Test
    void doitNePasConserverLeContenuDUnEvenementNonPrisEnCharge() {
        // Arrange
        String autre = "MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||RAS^O11|GX-22|P|2.5.1\r"
                + "PID|1||TREJ85041299^^^RAMQ^JHN||Tremblay^Jeanne";

        // Act
        ReceptionVue vue = recevoir(autre);

        // Assert
        assertThat(vue.motif()).contains("integration.evenement-non-pris-en-charge");
        assertThat(memoire.contenu(locataire, trace("GX-22").id())).isEmpty();
    }

    @Test
    void doitAnnulerLaTraceReserveeQuandLaReceptionEstRefusee() {
        // Arrange
        voisins.refuserLesAdministrations(AdministrationRefusee::voieSansCorrespondance);

        // Act
        recevoir(RasFabrique.ras("GX-23").texte());

        // Assert
        assertThat(memoire.messages()).extracting(message -> message.reception().statut()).containsExactly(StatutMessage.EXCEPTION);
    }

    @Test
    void doitNAnnoncerQuUneFoisUnMessageRefuseDeuxFois() {
        // Arrange
        voisins.refuserLesAdministrations(AdministrationRefusee::voieSansCorrespondance);
        recevoir(RasFabrique.ras("GX-24").texte());

        // Act
        recevoir(RasFabrique.ras("GX-24").texte());

        // Assert
        assertThat(annonces).hasSize(1);
    }

    @ParameterizedTest
    @MethodSource("refusDuJournal")
    void doitAnnulerAvecUnMotifExactUnRejeuQueLeJournalRefuse(RuntimeException refusDuJournal) {
        // Arrange
        voisins.refuserLesAdministrations(AdministrationRefusee::medicamentSansCorrespondance);
        recevoir(RasFabrique.ras("GX-25").texte());
        voisins.accepterLesAdministrations();
        erreurDuJournal = Optional.of(refusDuJournal);
        RejouerMessageCommande commande = new RejouerMessageCommande(locataire, trace("GX-25").id(), ACTEUR);

        // Act
        Throwable refus = catchThrowable(() -> rejeu.traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(RejeuNonJournalise.class).hasMessage(RejeuNonJournalise.CODE).hasCause(refusDuJournal);
        assertThat(trace("GX-25").reception().statut()).isEqualTo(StatutMessage.EXCEPTION);
        assertThat(memoire.contenu(locataire, trace("GX-25").id())).isPresent();
    }

    @Test
    void doitLaisserRemonterTelleQuelleUnePanneDuJournalPendantUnRejeu() {
        // Arrange
        voisins.refuserLesAdministrations(AdministrationRefusee::medicamentSansCorrespondance);
        recevoir(RasFabrique.ras("GX-26").texte());
        voisins.accepterLesAdministrations();
        IllegalStateException panne = new IllegalStateException("base indisponible");
        erreurDuJournal = Optional.of(panne);
        RejouerMessageCommande commande = new RejouerMessageCommande(locataire, trace("GX-26").id(), ACTEUR);

        // Act
        Throwable refus = catchThrowable(() -> rejeu.traiter(commande));

        // Assert
        assertThat(refus).isSameAs(panne);
        assertThat(trace("GX-26").reception().statut()).isEqualTo(StatutMessage.EXCEPTION);
        assertThat(memoire.contenu(locataire, trace("GX-26").id())).isPresent();
    }

    @Test
    void doitAcquitterSansEffetUnMessageDontAucuneDoseNEstEnregistree() {
        // Arrange
        voisins.ignorerLesAdministrations();

        // Act
        ReceptionVue vue = recevoir(RasFabrique.ras("GX-4").texte());

        // Assert
        assertThat(vue.statut()).isEqualTo("SANS_EFFET");
    }

    @ParameterizedTest(name = "{0}^{1} → {2}")
    @CsvSource({"RDE,O11,SANS_EFFET", "RDS,O13,SANS_EFFET", "RDE,O01,EXCEPTION", "RAS,O11,EXCEPTION"})
    void doitAccepterLesOrdonnancesEtDistributionsSansEffet(String type, String evenement, String statut) {
        // Arrange
        String message = "MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||" + type + "^" + evenement + "|GX-5|P|2.5.1\r"
                + "PID|1||TREJ85041299^^^RAMQ^JHN||Tremblay^Jeanne\rORC|RE|ORD-77|EXE-77\r"
                + "RXA|0|1|202611270800||GX-PIPTAZ45|4.5|g\rRXR|IV";

        // Act
        ReceptionVue vue = recevoir(message);

        // Assert
        assertThat(vue.statut()).isEqualTo(statut);
    }

    @Test
    void doitRattacherLeSejourDuNumeroDeVisite() {
        // Arrange
        UUID sejour = UUID.randomUUID();
        voisins.sejour(installation, "V-1001", new SejourRefVue(sejour, UUID.fromString(usager), installation, ADMINISTREE_LE));

        // Act
        recevoir(RasFabrique.ras("GX-6").visite("V-1001").texte());

        // Assert
        assertThat(voisins.administrations()).extracting(AdministrationRecueVue::sejourId).containsExactly(Optional.of(sejour.toString()));
    }

    @Test
    void doitRattacherADefautLeSejourEnCoursALInstantAdministre() {
        // Arrange
        UUID sejour = UUID.randomUUID();
        voisins.sejourEnCours(new SejourRefVue(sejour, UUID.fromString(usager), installation, ADMINISTREE_LE.minusDays(1)));

        // Act
        recevoir(RasFabrique.ras("GX-7").texte());

        // Assert
        assertThat(voisins.administrations()).extracting(AdministrationRecueVue::sejourId).containsExactly(Optional.of(sejour.toString()));
    }

    @ParameterizedTest(name = "visite {0} → {1}")
    @CsvSource({"V-INCONNUE,integration.sejour.inconnu", "V-AUTRE,integration.sejour.autre-patient"})
    void doitMettreEnExceptionUnSejourInconnuOuDUnAutreUsager(String visite, String motif) {
        // Arrange
        voisins.sejour(installation, "V-AUTRE", new SejourRefVue(UUID.randomUUID(), UUID.randomUUID(), installation, ADMINISTREE_LE));

        // Act
        ReceptionVue vue = recevoir(RasFabrique.ras("GX-8").visite(visite).texte());

        // Assert
        assertThat(vue.motif()).contains(motif);
    }

    @Test
    void doitMettreEnExceptionUnUsagerInconnuSansLInscrire() {
        // Act
        ReceptionVue vue = recevoir(RasFabrique.ras("GX-9").identifiants("INCO12345678^^^RAMQ^JHN").texte());

        // Assert
        assertThat(vue.motif()).contains("integration.patient.non-rapproche");
        assertThat(voisins.inscrits()).isEmpty();
    }

    @Test
    void doitConserverLeContenuDuMessageMisEnQuarantaine() {
        // Arrange
        voisins.refuserLesAdministrations(AdministrationRefusee::medicamentSansCorrespondance);
        String contenu = RasFabrique.ras("GX-10").texte();

        // Act
        ReceptionVue vue = recevoir(contenu);

        // Assert
        assertThat(vue.motif()).contains(AdministrationRefusee.MEDICAMENT);
        assertThat(memoire.contenu(locataire, trace("GX-10").id())).contains(contenu);
    }

    @Test
    void doitRejouerLeMessageEnQuarantaineEtEnEffacerLeContenu() {
        // Arrange
        voisins.refuserLesAdministrations(AdministrationRefusee::medicamentSansCorrespondance);
        recevoir(RasFabrique.ras("GX-11").texte());
        voisins.accepterLesAdministrations();
        MessageId message = trace("GX-11").id();

        // Act
        ReceptionVue vue = rejeu.traiter(new RejouerMessageCommande(locataire, message, ACTEUR));

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("TRAITE", Optional.empty(), false));
        assertThat(trace("GX-11").reception().statut()).isEqualTo(StatutMessage.TRAITE);
        assertThat(memoire.contenu(locataire, message)).isEmpty();
    }

    @Test
    void doitGarderEnQuarantaineUnMessageRejoueEncoreRefuse() {
        // Arrange
        voisins.refuserLesAdministrations(AdministrationRefusee::voieSansCorrespondance);
        recevoir(RasFabrique.ras("GX-12").texte());
        MessageId message = trace("GX-12").id();

        // Act
        ReceptionVue vue = rejeu.traiter(new RejouerMessageCommande(locataire, message, ACTEUR));

        // Assert
        assertThat(vue.motif()).contains(AdministrationRefusee.VOIE);
        assertThat(memoire.contenu(locataire, message)).isPresent();
    }

    @Test
    void doitRefuserDeRejouerUnMessageDejaTraite() {
        // Arrange
        recevoir(RasFabrique.ras("GX-13").texte());
        RejouerMessageCommande commande = new RejouerMessageCommande(locataire, trace("GX-13").id(), ACTEUR);

        // Act & Assert
        assertThatThrownBy(() -> rejeu.traiter(commande)).isInstanceOf(MessageNonRejouable.class)
                .hasMessage(MessageNonRejouable.DEJA_TRAITE);
    }

    @Test
    void doitRefuserDeRejouerUnMessageDontLeContenuNAPasEteConserve() {
        // Arrange
        MessageEntrant ancien = IntegrationFabrique.message(connecteur, "GX-ANCIEN", StatutMessage.EXCEPTION);
        memoire.enregistrer(ancien);
        RejouerMessageCommande commande = new RejouerMessageCommande(locataire, ancien.id(), ACTEUR);

        // Act & Assert
        assertThatThrownBy(() -> rejeu.traiter(commande)).hasMessage(MessageNonRejouable.CONTENU_ABSENT);
    }

    @Test
    void doitRefuserDeRejouerUnMessageInconnuDuTenant() {
        // Arrange
        RejouerMessageCommande commande = new RejouerMessageCommande(new LocataireId(UUID.randomUUID()),
                new MessageId(UUID.randomUUID()), ACTEUR);

        // Act & Assert
        assertThatThrownBy(() -> rejeu.traiter(commande)).isInstanceOf(MessageIntrouvable.class);
    }

    @Test
    void doitRefuserDeRejouerSurUnConnecteurDesactive() {
        // Arrange
        voisins.refuserLesAdministrations(AdministrationRefusee::uniteSansCorrespondance);
        recevoir(RasFabrique.ras("GX-14").texte());
        connecteur.desactiver();
        memoire.mettreAJour(connecteur);
        RejouerMessageCommande commande = new RejouerMessageCommande(locataire, trace("GX-14").id(), ACTEUR);

        // Act & Assert
        assertThatThrownBy(() -> rejeu.traiter(commande)).isInstanceOf(ConnecteurDesactive.class);
    }

    @Test
    void doitRefuserDeRejouerSansConnecteur() {
        // Arrange
        Connecteur disparu = IntegrationFabrique.connecteur(locataire, "DISPARU", installation);
        MessageEntrant orphelin = IntegrationFabrique.message(disparu, "GX-15", StatutMessage.EXCEPTION);
        memoire.enregistrer(orphelin);
        memoire.conserver(locataire, orphelin.id(), RasFabrique.ras("GX-15").texte());
        RejouerMessageCommande commande = new RejouerMessageCommande(locataire, orphelin.id(), ACTEUR);

        // Act & Assert
        assertThatThrownBy(() -> rejeu.traiter(commande)).isInstanceOf(ConnecteurIntrouvable.class);
    }

    private MessageEntrant trace(String controle) {
        return memoire.parControle(locataire, connecteur.id(), controle).orElseThrow();
    }

    private ReceptionVue recevoir(String contenu) {
        return reception.traiter(new RecevoirMessageCommande(locataire, "GESPHARX-HULL", contenu));
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.parse("2026-11-27T13:00:00Z");
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-27");
            }
        };
    }

}
