package ca.vinaitsolution.vinamedic.intervention.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DeposerNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DeposerNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Dépôt des notes au dossier de l'usager de bout en bout sur PostgreSQL réel (VM-13c, ADR 0060) : stratégie du tenant, dépôt créé à la
 * signature, envoi HL7 MDM à un moteur d'interface simulé, récupération et accusé par le système de l'établissement, rejeu,
 * divulgation consignée, permissions et isolement du tenant.
 */
class DepotsNotesControllerTest extends IntegrationPostgres {

    private static final String PARAMETRES = "/api/v1/intervention/parametres-notes";
    private static final String DEPOTS = "/api/v1/intervention/depots";
    private static final String NOTES = "/api/v1/intervention/notes";
    private static final String BON = "Hopital-2026";
    private static final String[] PERMISSIONS = {"intervention.lire", "intervention.creer", "intervention.modele.administrer",
            "intervention.note.rediger", "intervention.note.signer"};

    private final UUID locataire = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final String pharmacienne = Jetons.porteur(locataire, PERMISSIONS);
    private final String interfaces = Jetons.porteur(locataire, "intervention.depot.administrer");
    private final String dci = Jetons.porteur(locataire, "intervention.depot.recuperer");
    private final DonneesInterventionEssai donnees = new DonneesInterventionEssai(proprietaire(), locataire);
    private ServerSocket moteur;

    @Autowired
    private HachageMotDePasse hachage;

    @Autowired
    private DeposerNotesGestionnaire depot;

    @Autowired
    private PlatformTransactionManager transactions;

    @BeforeEach
    void preparer() {
        donnees.usager(patient);
        donnees.catalogues();
        donnees.typesDocuments();
        String sujet = Jetons.sujet(PERMISSIONS);
        proprietaire().sql("INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, empreinte_mot_de_passe) "
                + "VALUES (:t::uuid, md5(:t || :s)::uuid, 'pharm@cisss.qc.ca', :e)").param("t", locataire.toString()).param("s", sujet)
                .param("e", hachage.hacher(new MotDePasse(BON)).valeur()).update();
        proprietaire().sql("INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, "
                + "verrouillage_minutes, validite_lien_minutes, longueur_minimale) VALUES (:t, true, 5, 15, 15, 8)").param("t", locataire)
                .update();
        proprietaire().sql("INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) VALUES (:t, :i, '127.0.0.0/8', "
                + "'Machine locale')").param("t", locataire).param("i", UUID.randomUUID()).update();
    }

    @AfterEach
    void arreter() throws IOException {
        if (moteur != null) {
            moteur.close();
        }
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String version, String corps) throws Exception {
        MockHttpServletRequestBuilder avecCorps = requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON)
                .content(corps);
        return mvc.perform(version == null ? avecCorps : avecCorps.header(HttpHeaders.IF_MATCH, version));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private void strategie(String corps) throws Exception {
        envoyer(put(PARAMETRES + "/depot"), interfaces, null, corps).andExpect(status().isNoContent());
    }

    /** Note générée d'un modèle puis signée (ressaisie du mot de passe). */
    private String noteSignee() throws Exception {
        String modele = envoyer(post("/api/v1/intervention/modeles-notes"), pharmacienne, null, "{\"code\": \"REVISION\", \"libelles\": "
                + "{\"fr-CA\": \"Révision\"}, \"typeDocument\": \"NOTE-ATB\", \"corps\": \"Le {{date}} : {{type}}.\", \"estActif\": true}")
                .andExpect(status().isCreated()).andReturn().getResponse().getHeader(HttpHeaders.LOCATION);
        String intervention = JsonPath.read(envoyer(post("/api/v1/intervention/interventions"), pharmacienne, null,
                "{\"patientId\": \"" + patient + "\", \"type\": \"DESESCALADE\", \"recommandation\": \"Passer à la ceftriaxone\"}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        String chemin = envoyer(post("/api/v1/intervention/interventions/" + intervention + "/notes"), pharmacienne, null,
                "{\"modeleId\": \"" + modele.substring(modele.lastIndexOf('/') + 1) + "\"}").andExpect(status().isCreated()).andReturn()
                .getResponse().getHeader(HttpHeaders.LOCATION);
        String note = chemin.substring(chemin.lastIndexOf('/') + 1);
        envoyer(post(NOTES + "/" + note + "/signature"), pharmacienne, "\"0\"", "{\"motDePasse\": \"" + BON + "\"}")
                .andExpect(status().isNoContent());
        return note;
    }

    private String premierDepot(String note) throws Exception {
        return JsonPath.read(lire(pharmacienne, NOTES + "/" + note + "/depots").andReturn().getResponse().getContentAsString(), "$[0].id");
    }

    private List<String> natures(String note) {
        return proprietaire().sql("SELECT nature FROM audit.consultation_sensible WHERE locataire_id = :t AND element_id = :n::uuid "
                + "ORDER BY horodatage").param("t", locataire).param("n", note).query(String.class).list();
    }

    /** Moteur d'interface simulé sur la boucle locale : lit le MDM et accuse AA avec l'identifiant du message reçu. */
    private CompletableFuture<String> moteurQuiAccepte() throws IOException {
        moteur = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        return CompletableFuture.supplyAsync(() -> {
            try (Socket client = moteur.accept()) {
                String recu = trame(client.getInputStream());
                String controle = recu.split("\r")[0].split("\\|", -1)[9];
                client.getOutputStream().write(("\u000BMSH|^~\\&|DCI|CISSS|VINAMEDIC|VINAMEDIC|20261202||ACK|A1|P|2.5\rMSA|AA|" + controle
                        + "\r\u001C\r").getBytes(StandardCharsets.UTF_8));
                client.getOutputStream().flush();
                return recu;
            } catch (IOException erreur) {
                return "";
            }
        });
    }

    private static String trame(InputStream entree) throws IOException {
        ByteArrayOutputStream lu = new ByteArrayOutputStream();
        int octet = entree.read();
        while (octet != 0x1C && octet != -1) {
            if (octet != 0x0B) {
                lu.write(octet);
            }
            octet = entree.read();
        }
        entree.read();
        return lu.toString(StandardCharsets.UTF_8);
    }

    @Test
    void doitChoisirHl7EtRelireLaStrategieAvecLesParametres() throws Exception {
        // Act
        ResultActions choix = envoyer(put(PARAMETRES + "/depot"), interfaces, null,
                "{\"strategie\": \"HL7_MDM\", \"hote\": \"moteur.cisss.qc.ca\", \"port\": 2575, \"estTls\": true}");

        // Assert
        choix.andExpect(status().isNoContent());
        lire(interfaces, PARAMETRES).andExpect(status().isOk()).andExpect(jsonPath("$.strategieDepot").value("HL7_MDM"))
                .andExpect(jsonPath("$.destinationDepot.hote").value("moteur.cisss.qc.ca"))
                .andExpect(jsonPath("$.destinationDepot.port").value(2575)).andExpect(jsonPath("$.destinationDepot.estTls").value(true));
    }

    @Test
    void doitNommerLeChampDUneStrategieRefusee() throws Exception {
        // Act
        ResultActions inconnue = envoyer(put(PARAMETRES + "/depot"), interfaces, null, "{\"strategie\": \"DSQ\"}");

        // Assert
        inconnue.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("strategieDepot"));
        envoyer(put(PARAMETRES + "/depot"), interfaces, null, "{\"strategie\": \"HL7_MDM\", \"hote\": \" \"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("destinationDepot"))
                .andExpect(jsonPath("$.erreurs[0].code").value("intervention.depot.destination-requise"));
    }

    @Test
    void doitDeposerParHl7ALaSignatureEtConsignerLaDivulgation() throws Exception {
        // Arrange
        CompletableFuture<String> recu = moteurQuiAccepte();
        strategie("{\"strategie\": \"HL7_MDM\", \"hote\": \"127.0.0.1\", \"port\": " + moteur.getLocalPort() + "}");
        String note = noteSignee();

        // Act
        new TransactionTemplate(transactions).executeWithoutResult(etat -> depot.traiter(new DeposerNotesCommande(new LocataireId(locataire))));

        // Assert
        assertThat(recu.get()).contains("MDM^T02^MDM_T02", "TXA|1|NOTE-ATB|AP|", note + "-v1", "|AU|");
        lire(pharmacienne, NOTES + "/" + note + "/depots").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].statut").value("DEPOSE")).andExpect(jsonPath("$[0].strategie").value("HL7_MDM"))
                .andExpect(jsonPath("$[0].version").value(1));
        assertThat(natures(note)).contains("NOTE_DEPOSEE");
    }

    @Test
    void doitRemettreLeDocumentAuSystemeQuiRecupereEtAccepterSonAccuseUneFois() throws Exception {
        // Arrange
        strategie("{\"strategie\": \"RECUPERATION\"}");
        String note = noteSignee();
        String depot = JsonPath.read(lire(dci, DEPOTS + "?statut=EN_ATTENTE&strategie=RECUPERATION").andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1)).andReturn().getResponse().getContentAsString(), "$.elements[0].id");

        // Act
        ResultActions document = lire(dci, DEPOTS + "/" + depot + "/document");

        // Assert
        document.andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
        assertThat(natures(note)).contains("NOTE_DEPOSEE");
        envoyer(post(DEPOTS + "/" + depot + "/accuse"), dci, null, "").andExpect(status().isNoContent());
        envoyer(post(DEPOTS + "/" + depot + "/accuse"), dci, null, "").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("intervention.depot.non-recuperable"));
        lire(dci, DEPOTS + "?statut=DEPOSE").andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitRejouerUnDepotEnEchecApresCinqEnvoisImpossibles() throws Exception {
        // Arrange
        moteur = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        int ferme = moteur.getLocalPort();
        moteur.close();
        strategie("{\"strategie\": \"HL7_MDM\", \"hote\": \"127.0.0.1\", \"port\": " + ferme + "}");
        String note = noteSignee();
        cinqPassages();
        String depot = premierDepot(note);

        // Act
        ResultActions rejeu = envoyer(post(DEPOTS + "/" + depot + "/rejeu"), interfaces, null, "");

        // Assert
        rejeu.andExpect(status().isNoContent());
        lire(interfaces, DEPOTS + "?statut=EN_ATTENTE").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].tentatives").value(0));
    }

    /** Cinq passages de l'envoi planifié, chacun dans sa transaction (le moteur reste injoignable : le dépôt finit en échec). */
    private void cinqPassages() {
        TransactionTemplate transaction = new TransactionTemplate(transactions);
        IntStream.range(0, DepotNote.TENTATIVES_MAXIMALES).forEach(passage -> transaction.executeWithoutResult(etat ->
                depot.traiter(new DeposerNotesCommande(new LocataireId(locataire)))));
    }

    @Test
    void doitRefuserDeRejouerUnDepotQuiNEstPasEnEchec() throws Exception {
        // Arrange
        strategie("{\"strategie\": \"RECUPERATION\"}");
        String depot = premierDepot(noteSignee());

        // Act
        ResultActions rejeu = envoyer(post(DEPOTS + "/" + depot + "/rejeu"), interfaces, null, "");

        // Assert
        rejeu.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("intervention.depot.non-rejouable"));
    }

    @Test
    void doitRefuserUnFiltreInconnuSurSonChamp() throws Exception {
        // Act
        ResultActions liste = lire(dci, DEPOTS + "?statut=PERDU");

        // Assert
        liste.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("statut"));
    }

    @Test
    void doitTaireLeDepotDUnAutreTenant() throws Exception {
        // Arrange
        strategie("{\"strategie\": \"RECUPERATION\"}");
        String depot = premierDepot(noteSignee());

        // Act
        ResultActions document = lire(Jetons.porteur(UUID.randomUUID(), "intervention.depot.recuperer"), DEPOTS + "/" + depot + "/document");

        // Assert
        document.andExpect(status().isNotFound());
    }

    @Test
    void doitSeparerLesPermissionsDuDepot() throws Exception {
        // Arrange
        String depot = UUID.randomUUID().toString();

        // Act
        ResultActions strategieParLaPharmacienne = envoyer(put(PARAMETRES + "/depot"), pharmacienne, null, "{\"strategie\": \"AUCUN\"}");

        // Assert
        strategieParLaPharmacienne.andExpect(status().isForbidden());
        envoyer(post(DEPOTS + "/" + depot + "/rejeu"), dci, null, "").andExpect(status().isForbidden());
        lire(interfaces, DEPOTS + "/" + depot + "/document").andExpect(status().isForbidden());
        lire(pharmacienne, DEPOTS).andExpect(status().isForbidden());
    }
}
