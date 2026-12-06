package ca.vinaitsolution.vinamedic.integration.application;

import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourRefVue;
import java.util.stream.Collectors;
import java.util.Arrays;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CompletionVue;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.JournalMessagesGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RapprochementPatientGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementAdtGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementOruGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurDesactive;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationFabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationMemoire;
import ca.vinaitsolution.vinamedic.integration.doublure.PortsVoisinsFixes;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AnnulationVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PassageVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourDejaExistant;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Réception des messages ADT (ST-01, règles 2 à 7, CA-1 à CA-8) avec des doublures des ports voisins. */
class RecevoirMessageTest {

    private static final LocalDateTime MOMENT = LocalDateTime.parse("2026-11-02T08:30");
    private static final Instant MAINTENANT = Instant.parse("2026-11-02T13:31:00Z");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID installation = UUID.randomUUID();
    private final IntegrationMemoire memoire = new IntegrationMemoire();
    private final PortsVoisinsFixes voisins = new PortsVoisinsFixes();
    private final Connecteur connecteur = IntegrationFabrique.connecteur(locataire, "CLINIBASE-HULL", installation);
    private int unitesDeTravail;
    private final RecevoirMessageGestionnaire reception = new RecevoirMessageGestionnaire(memoire,
            new JournalMessagesGestionnaire(memoire, memoire,
                    new JournalMessagesGestionnaire.Outils(UUID::randomUUID, horloge(), evenement -> { })),
            new TraitementMessageGestionnaire(
                    new TraitementAdtGestionnaire(voisins, new RapprochementPatientGestionnaire(voisins), voisins),
                    new TraitementOruGestionnaire(new RapprochementPatientGestionnaire(voisins), voisins, voisins, voisins),
                    new TraitementPharmacieGestionnaire(new RapprochementPatientGestionnaire(voisins), voisins, voisins)), new ParTransaction());
    private UUID urgence;

    @BeforeEach
    void configurer() {
        memoire.ajouter(connecteur);
        urgence = voisins.unite(installation, "URG");
    }

    @Test
    void doitInscrireUnPatientInconnuPuisLAdmettre() {
        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("TRAITE", Optional.empty(), false));
        assertThat(voisins.inscrits()).singleElement().satisfies(patient -> {
            assertThat(patient.nom()).isEqualTo("Tremblay");
            assertThat(patient.dateNaissance()).isEqualTo(LocalDate.parse("1985-04-12"));
            assertThat(patient.identifiants()).containsExactly(
                    new PatientSourceVue.Identifiant("DOSSIER", Optional.of(installation.toString()), "H-123"),
                    new PatientSourceVue.Identifiant("NAM", Optional.empty(), "TREJ85041299"));
            assertThat(patient.sexe()).contains(new PatientSourceVue.Sexe(connecteur.parametres().systemeSource(), "F"));
        });
        assertThat(voisins.admissions()).containsExactly(new AdmissionVue(PortsVoisinsFixes.PATIENT_INSCRIT,
                installation.toString(), "V-1001", urgence.toString(), MOMENT, new AdmissionVue.Profil(connecteur.parametres().systemeSource(),
                Optional.of("F"), Optional.of(LocalDate.parse("1985-04-12")))));
        // Réservation de la trace, traitement et issue : une seule unité de travail (séquence S1, VM-04).
        assertThat(unitesDeTravail).isEqualTo(1);
    }

    /** VM-20 (EF-22) : l'inscription d'un usager à l'urgence ou en externe (A04 de Med-Urge, Stat-Urgence, eClinibase) ouvre un séjour. */
    @Test
    void doitOuvrirUnSejourALInscriptionDUnUsager() {
        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A04", "M1").texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("TRAITE", Optional.empty(), false));
        assertThat(voisins.admissions()).singleElement().satisfies(admission -> {
            assertThat(admission.numeroVisite()).isEqualTo("V-1001");
            assertThat(admission.uniteId()).isEqualTo(urgence.toString());
            assertThat(admission.moment()).isEqualTo(MOMENT);
        });
    }

    @Test
    void doitRapprocherLePatientParSonDossier() {
        // Arrange
        String connu = UUID.randomUUID().toString();
        voisins.patient("DOSSIER", "H-123", connu);

        // Act
        recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Assert
        assertThat(voisins.inscrits()).isEmpty();
        assertThat(voisins.admissions()).extracting(AdmissionVue::patientId).containsExactly(connu);
    }

    @Test
    void doitRapprocherLePatientParSonIdentifiantProvincialADefautDeDossier() {
        // Arrange
        String connu = UUID.randomUUID().toString();
        voisins.patient("NAM", "TREJ85041299", connu);

        // Act
        recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Assert
        assertThat(voisins.admissions()).extracting(AdmissionVue::patientId).containsExactly(connu);
    }

    @Test
    void doitMettreEnExceptionUneIdentiteAmbigue() {
        // Arrange
        voisins.patient("DOSSIER", "H-123", UUID.randomUUID().toString(), UUID.randomUUID().toString());

        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("EXCEPTION", Optional.of("patient.identite.ambigue"), false));
        assertThat(voisins.admissions()).isEmpty();
        assertThat(voisins.inscrits()).isEmpty();
    }

    @Test
    void doitMettreEnExceptionUnMessageSansIdentifiantConfigure() {
        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A01", "M1").identifiants("X-1^^^HULL^PI").texte());

        // Assert
        assertThat(vue.motif()).contains("integration.identifiant-absent");
    }

    @ParameterizedTest
    @CsvSource({"A01,ICU", "A01,''", "A02,ICU", "A02,''"})
    void doitMettreEnExceptionUneUniteInconnueSansRienEnregistrer(String evenement, String unite) {
        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt(evenement, "M1").unite(unite).texte());

        // Assert
        assertThat(vue.motif()).contains("integration.unite-inconnue");
        assertThat(voisins.inscrits()).isEmpty();
        assertThat(voisins.passages()).isEmpty();
    }

    @Test
    void doitTransfererVersLUniteTransmise() {
        // Arrange
        UUID medecine = voisins.unite(installation, "MED");

        // Act
        recevoir(Hl7Fabrique.adt("A02", "M2").unite("MED").texte());

        // Assert
        assertThat(voisins.passages()).containsExactly(new PassageVue(installation.toString(), "V-1001",
                Optional.of(medecine.toString()), MOMENT));
    }

    @Test
    void doitFaireSortirSansConsulterLUnite() {
        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A03", "M3").unite("INCONNUE").texte());

        // Assert
        assertThat(vue.statut()).isEqualTo("TRAITE");
        assertThat(voisins.passages()).containsExactly(new PassageVue(installation.toString(), "V-1001", Optional.empty(),
                MOMENT));
    }

    @ParameterizedTest(name = "{0} → annulation {1}")
    @CsvSource({"A11, ADMISSION", "A12, TRANSFERT", "A13, SORTIE"})
    void doitTransmettreLAnnulationAuParcours(String evenement, String nature) {
        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt(evenement, "M1").texte());

        // Assert
        assertThat(vue.statut()).isEqualTo("TRAITE");
        assertThat(voisins.annulations()).containsExactly(new AnnulationVue(installation.toString(), "V-1001", nature, MOMENT));
        assertThat(voisins.inscrits()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"A08,SANS_EFFET,", "A40,EXCEPTION,integration.fusion-a-valider",
            "A05,EXCEPTION,integration.evenement-non-pris-en-charge"})
    void doitTraiterChaqueEvenementSelonSaNature(String evenement, String statut, String motif) {
        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt(evenement, "M1").texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue(statut, Optional.ofNullable(motif), false));
    }

    /** ST-16 a, CA-1 : le contexte clinique de l'A01 est transmis au parcours avec le système source du connecteur. */
    @Test
    void doitTransmettreLeContexteCliniqueDeLAdmission() {
        // Act
        recevoir(clinique(Hl7Fabrique.adt("A01", "M1").texte()));

        // Assert
        assertThat(voisins.completions()).singleElement().satisfies(completion -> {
            assertThat(completion.systemeSource()).isEqualTo("CLINIBASE");
            assertThat(completion.numeroVisite()).isEqualTo("V-1001");
            assertThat(completion.clinique().medecinTraitant()).contains(new CompletionVue.Medecin("M123", "Marie Tremblay"));
            assertThat(completion.clinique().specialite()).contains("MED");
            assertThat(completion.clinique().raisonAdmission()).contains("ORTHO");
            assertThat(completion.clinique().diagnostic()).contains(new CompletionVue.Diagnostic("A41.9", "Sepsis", "I10C"));
        });
    }

    /** ST-16 a, CA-2 : un A08 portant un contexte clinique complète un séjour connu ; inconnu, il reste sans effet. */
    @ParameterizedTest
    @CsvSource({"V-1001, TRAITE", "V-AUTRE, SANS_EFFET"})
    void doitCompleterLeSejourParUnA08(String visiteConnue, String statut) {
        // Arrange
        voisins.sejour(installation, visiteConnue, new SejourRefVue(UUID.randomUUID(), UUID.randomUUID(), installation, MOMENT));

        // Act
        ReceptionVue vue = recevoir(clinique(Hl7Fabrique.adt("A08", "M2").texte()));

        // Assert
        assertThat(vue.statut()).isEqualTo(statut);
    }

    @Test
    void doitTransmettreLeContexteCliniqueDUnTransfert() {
        // Arrange
        voisins.sejour(installation, "V-1001", new SejourRefVue(UUID.randomUUID(), UUID.randomUUID(), installation, MOMENT));
        voisins.unite(installation, "MED");

        // Act
        recevoir(clinique(Hl7Fabrique.adt("A02", "M3").unite("MED").texte()));

        // Assert
        assertThat(voisins.completions()).singleElement().extracting(completion -> completion.clinique().specialite()).isEqualTo(Optional.of("MED"));
    }

    @Test
    void doitConsignerLIssueSansContenu() {
        // Act
        recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Assert
        assertThat(memoire.messages()).singleElement().extracting(MessageEntrant::reception)
                .isEqualTo(new MessageEntrant.Reception("M1", "A01", StatutMessage.TRAITE, Optional.empty(), MAINTENANT));
    }

    @Test
    void doitAcquitterUnDoublonSansLeRetraiter() {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("TRAITE", Optional.empty(), true));
        assertThat(voisins.admissions()).hasSize(1);
        assertThat(memoire.messages()).hasSize(1);
    }

    @Test
    void doitRetraiterUnMessageEnExceptionRenvoyeEnRemplacantSaTrace() {
        // Arrange
        recevoir(Hl7Fabrique.adt("A01", "M1").unite("ICU").texte());
        voisins.unite(installation, "ICU");

        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A01", "M1").unite("ICU").texte());

        // Assert
        assertThat(vue.statut()).isEqualTo("TRAITE");
        assertThat(memoire.messages()).singleElement().extracting(message -> message.reception().statut())
                .isEqualTo(StatutMessage.TRAITE);
    }

    @Test
    void doitConsignerLeCodeDuChampRefuseParUneValidation() {
        // Arrange
        voisins.refuserLeParcours(() -> ValidationEchouee.surLeChamp("numeroVisite", "parcours.sejour.numero-invalide"));

        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Assert
        assertThat(vue.motif()).contains("parcours.sejour.numero-invalide");
    }

    @Test
    void doitConsignerLeCodeDUnRefusDuParcours() {
        // Arrange
        voisins.refuserLeParcours(SejourDejaExistant::new);

        // Act
        ReceptionVue vue = recevoir(Hl7Fabrique.adt("A01", "M1").texte());

        // Assert
        assertThat(vue.motif()).contains("parcours.sejour.deja-existant");
    }

    @Test
    void doitRefuserUnConnecteurInconnuDuTenant() {
        // Arrange
        RecevoirMessageCommande commande = new RecevoirMessageCommande(new LocataireId(UUID.randomUUID()), "CLINIBASE-HULL",
                Hl7Fabrique.adt("A01", "M1").texte());

        // Act & Assert
        assertThatExceptionOfType(ConnecteurIntrouvable.class).isThrownBy(() -> reception.traiter(commande));
    }

    @Test
    void doitRefuserToutMessageDUnConnecteurDesactive() {
        // Arrange
        connecteur.desactiver();
        memoire.mettreAJour(connecteur);
        RecevoirMessageCommande commande = commande(Hl7Fabrique.adt("A01", "M1").texte());

        // Act & Assert
        assertThatExceptionOfType(ConnecteurDesactive.class).isThrownBy(() -> reception.traiter(commande));
    }

    @Test
    void doitRefuserUnMessageIllisibleSansLeConsigner() {
        // Arrange
        RecevoirMessageCommande commande = commande("MSH|ceci n'est pas un ADT");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> reception.traiter(commande));
    }

    @Test
    void doitMasquerLeContenuDansLaTraceDeLaCommande() {
        // Arrange
        RecevoirMessageCommande commande = commande(Hl7Fabrique.adt("A01", "M1").texte());

        // Act
        String trace = commande.toString();

        // Assert
        assertThat(trace).doesNotContain("Tremblay", "H-123").contains("CLINIBASE-HULL", "***");
    }

    private ReceptionVue recevoir(String contenu) {
        return reception.traiter(commande(contenu));
    }

    private RecevoirMessageCommande commande(String contenu) {
        return new RecevoirMessageCommande(locataire, "CLINIBASE-HULL", contenu);
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return MAINTENANT;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-02");
            }
        };
    }

    /** Unité de travail comptée : le traitement s'y exécute une fois par message appliqué. */
    private final class ParTransaction implements UniteDeTravail {

        @Override
        public <T> T executer(Supplier<T> traitement) {
            unitesDeTravail++;
            return memoire.executer(traitement);
        }
    }

    /** Message enrichi (ST-16 a) : médecin traitant PV1-7, spécialité PV1-10, raison PV2-3, diagnostic DG1 de type A. */
    private static String clinique(String brut) {
        return Arrays.stream(brut.split("\r")).map(segment -> {
            if (!segment.startsWith("PV1|")) {
                return segment;
            }
            String[] champs = segment.split("\\|", -1);
            champs[7] = "M123^Tremblay^Marie";
            champs[10] = "MED";
            return String.join("|", champs);
        }).collect(Collectors.joining("\r")) + "\rPV2|||ORTHO^Orthopedie\rDG1|1||A41.9^Sepsis^I10C|||A";
    }
}
