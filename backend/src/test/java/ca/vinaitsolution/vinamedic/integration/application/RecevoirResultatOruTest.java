package ca.vinaitsolution.vinamedic.integration.application;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.JournalMessagesGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RapprochementPatientGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementAdtGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementOruGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationFabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationMemoire;
import ca.vinaitsolution.vinamedic.integration.doublure.OruFabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.PortsVoisinsFixes;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourRefVue;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Réception des ORU^R01 (ST-01 bis, règles 4, 7, 8 ; CA-1, CA-3, CA-5) avec des doublures des ports voisins. */
class RecevoirResultatOruTest {

    private static final LocalDateTime PRELEVEMENT = LocalDateTime.parse("2026-11-02T07:00");
    private static final LocalDateTime ADMISSION = LocalDateTime.parse("2026-11-01T07:00");
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID installation = UUID.randomUUID();
    private final IntegrationMemoire memoire = new IntegrationMemoire();
    private final PortsVoisinsFixes voisins = new PortsVoisinsFixes();
    private final Connecteur connecteur = IntegrationFabrique.connecteur(locataire, "SIL-HULL", installation);
    private final RapprochementPatientGestionnaire rapprochement = new RapprochementPatientGestionnaire(voisins);
    private final RecevoirMessageGestionnaire reception = new RecevoirMessageGestionnaire(memoire,
            new JournalMessagesGestionnaire(memoire, memoire,
                    new JournalMessagesGestionnaire.Outils(UUID::randomUUID, horloge(), evenement -> { })),
            new TraitementMessageGestionnaire(new TraitementAdtGestionnaire(voisins, rapprochement, voisins),
                    new TraitementOruGestionnaire(rapprochement, voisins, voisins, voisins),
                        new TraitementPharmacieGestionnaire(rapprochement, voisins, voisins)), new ParTransaction());

    @BeforeEach
    void configurer() {
        memoire.ajouter(connecteur);
    }

    @Test
    void doitRemettreLeResultatAuLaboratoirePourLePatientInscrit() {
        // Act
        ReceptionVue vue = recevoir(OruFabrique.oru("ORU-1").texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("TRAITE", Optional.empty(), false));
        assertThat(voisins.resultats()).containsExactly(new ResultatRecuVue(PortsVoisinsFixes.PATIENT_INSCRIT,
                Optional.empty(), "CLINIBASE", "L-1", "FINAL", "BC", PRELEVEMENT,
                List.of(new ResultatRecuVue.Observation(OruFabrique.OBSERVATION_ORGANISME, "MRSA")),
                new ResultatRecuVue.Demande("600-7", Optional.empty())));
        assertThat(memoire.parControle(locataire, connecteur.id(), "ORU-1")).get()
                .extracting(message -> message.reception().evenement()).isEqualTo("R01");
    }

    @Test
    void doitRemettreLesObxALaMicrobiologieEtLesSeulesValeursAuLaboratoire() {
        // Arrange
        String groupe = String.join("\r", OruFabrique.obr("L-1", "P", "BC", OruFabrique.PRELEVEMENT),
                "OBX|1|CWE|11475-1||MRSA", "OBX|2|ST|VAN|1||||R|||P||||||MIC");

        // Act
        recevoir(OruFabrique.oru("ORU-1").groupes(groupe).texte());

        // Assert
        assertThat(voisins.resultats()).singleElement().extracting(ResultatRecuVue::observations).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ResultatRecuVue.Observation(OruFabrique.OBSERVATION_ORGANISME, "MRSA"));
        assertThat(voisins.antibiogrammes()).containsExactly(new AntibiogrammesRecusVue("CLINIBASE", "L-1", "PRELIMINAIRE",
                installation.toString(), List.of(new AntibiogrammesRecusVue.Observation("11475-1", "", "MRSA", "", "", ""),
                new AntibiogrammesRecusVue.Observation("VAN", "1", "", "", "R", "MIC")), Optional.empty()));
    }

    @Test
    void doitRemettreLeParentDUnObrEnfantALaMicrobiologieEtSonResultatAuLaboratoire() {
        // Arrange
        String enfant = OruFabrique.obr("L-1-ATB", "P", "BC", OruFabrique.PRELEVEMENT) + "|11475-1^1^MRSA|||^L-1&SIL";

        // Act
        recevoir(OruFabrique.oru("ORU-1").groupes(OruFabrique.groupe("L-1", "F", "BC", "MRSA"), enfant + "\rOBX|1|ST|VAN|||||R")
                .texte());

        // Assert
        assertThat(voisins.resultats()).extracting(ResultatRecuVue::identifiantSource, ResultatRecuVue::statut)
                .containsExactly(tuple("L-1", "FINAL"), tuple("L-1-ATB", "PRELIMINAIRE"));
        assertThat(voisins.antibiogrammes()).extracting(AntibiogrammesRecusVue::parent).containsExactly(Optional.empty(),
                Optional.of(new AntibiogrammesRecusVue.Parent("L-1", "1", "MRSA")));
        assertThat(voisins.resultats()).extracting(ResultatRecuVue::demande).containsExactly(
                new ResultatRecuVue.Demande("600-7", Optional.empty()), new ResultatRecuVue.Demande("600-7", Optional.of("L-1")));
    }

    @Test
    void doitRapprocherLePatientConnuSansLInscrire() {
        // Arrange
        String connu = UUID.randomUUID().toString();
        voisins.patient("DOSSIER", "H-123", connu);

        // Act
        recevoir(OruFabrique.oru("ORU-1").texte());

        // Assert
        assertThat(voisins.inscrits()).isEmpty();
        assertThat(voisins.resultats()).extracting(ResultatRecuVue::patientId).containsExactly(connu);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"P, PRELIMINAIRE", "F, FINAL", "C, CORRIGE"})
    void doitTraduireLeStatutHl7(String hl7, String statut) {
        // Act
        recevoir(OruFabrique.oru("ORU-1").groupes(OruFabrique.groupe("L-1", hl7, "BC")).texte());

        // Assert
        assertThat(voisins.resultats()).extracting(ResultatRecuVue::statut).containsExactly(statut);
    }

    @Test
    void doitMettreEnExceptionUnStatutNonPrisEnCharge() {
        // Act
        ReceptionVue vue = recevoir(OruFabrique.oru("ORU-1").groupes(OruFabrique.groupe("L-1", "X", "BC")).texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("EXCEPTION",
                Optional.of("integration.resultat.statut-non-pris-en-charge"), false));
        assertThat(voisins.resultats()).isEmpty();
    }

    @Test
    void doitMettreEnExceptionUnOruAutreQueR01() {
        // Act
        ReceptionVue vue = recevoir(OruFabrique.oru("ORU-1").evenement("R30").texte());

        // Assert
        assertThat(vue.motif()).contains("integration.evenement-non-pris-en-charge");
        assertThat(voisins.inscrits()).isEmpty();
    }

    @Test
    void doitRattacherLeResultatAuSejourDuPatient() {
        // Arrange
        String connu = UUID.randomUUID().toString();
        UUID sejour = UUID.randomUUID();
        voisins.patient("DOSSIER", "H-123", connu);
        voisins.sejour(installation, "V-1001", new SejourRefVue(sejour, UUID.fromString(connu), installation, ADMISSION));

        // Act
        recevoir(OruFabrique.oru("ORU-1").visite("V-1001").texte());

        // Assert
        assertThat(voisins.resultats()).extracting(ResultatRecuVue::sejourId).containsExactly(Optional.of(sejour.toString()));
    }

    @Test
    void doitMettreEnExceptionUnSejourInconnu() {
        // Act
        ReceptionVue vue = recevoir(OruFabrique.oru("ORU-1").visite("V-404").texte());

        // Assert
        assertThat(vue.motif()).contains("integration.sejour.inconnu");
        assertThat(voisins.resultats()).isEmpty();
    }

    @Test
    void doitMettreEnExceptionLeSejourDUnAutrePatient() {
        // Arrange
        voisins.patient("DOSSIER", "H-123", UUID.randomUUID().toString());
        voisins.sejour(installation, "V-1001", new SejourRefVue(UUID.randomUUID(), UUID.randomUUID(), installation, ADMISSION));

        // Act
        ReceptionVue vue = recevoir(OruFabrique.oru("ORU-1").visite("V-1001").texte());

        // Assert
        assertThat(vue.motif()).contains("integration.sejour.autre-patient");
    }

    @Test
    void doitRemettreChaqueResultatDuMessage() {
        // Act
        recevoir(OruFabrique.oru("ORU-1").groupes(OruFabrique.groupe("L-1", "F", "BC", "MRSA"),
                OruFabrique.groupeSpm("L-2", "UR")).texte());

        // Assert
        assertThat(voisins.resultats()).extracting(ResultatRecuVue::identifiantSource, ResultatRecuVue::codeSpecimen)
                .containsExactly(tuple("L-1", "BC"),
                        tuple("L-2", "UR"));
    }

    @Test
    void doitMettreEnExceptionLeRefusDuLaboratoireAvecSonCode() {
        // Arrange
        voisins.refuserLesResultats(CorrespondanceAbsente::organisme);

        // Act
        ReceptionVue vue = recevoir(OruFabrique.oru("ORU-1").texte());

        // Assert
        assertThat(vue).isEqualTo(new ReceptionVue("EXCEPTION", Optional.of(CorrespondanceAbsente.ORGANISME), false));
        assertThat(memoire.parControle(locataire, connecteur.id(), "ORU-1")).get()
                .extracting(message -> message.reception().statut()).isEqualTo(StatutMessage.EXCEPTION);
    }

    private ReceptionVue recevoir(String contenu) {
        return reception.traiter(new RecevoirMessageCommande(locataire, "SIL-HULL", contenu));
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.parse("2026-11-02T13:31:00Z");
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-02");
            }
        };
    }

    private static final class ParTransaction implements UniteDeTravail {

        @Override
        public <T> T executer(Supplier<T> traitement) {
            return traitement.get();
        }
    }
}
