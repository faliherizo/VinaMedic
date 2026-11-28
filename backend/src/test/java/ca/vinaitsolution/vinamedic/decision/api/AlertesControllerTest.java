package ca.vinaitsolution.vinamedic.decision.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PrioriteAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-10 sur PostgreSQL réel, alertes (CA-10) : liste paginée par rang de priorité, filtres, « nouvelle du jour », lecture avec
 * ETag, vue, report, impertinence (If-Match, 428, 409), 403 par permission, 404 inter-tenant, 400 nommant le champ.
 */
class AlertesControllerTest extends IntegrationPostgres {

    private static final String ALERTES = "/api/v1/decision/alertes";
    private static final LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));

    private final UUID locataire = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final String lecteur = Jetons.porteur(locataire, "decision.alertes.lire");
    private final String pharmacien = Jetons.porteur(locataire, "decision.alertes.lire", "decision.alertes.traiter");
    private final String voisin = Jetons.porteur(UUID.randomUUID(), "decision.alertes.lire", "decision.alertes.traiter");

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    /** Alerte émise aujourd'hui pour une nouvelle règle, au rang de priorité donné. */
    private String emise(String code, int rang, UUID usager) {
        RegleDepistage regle = DecisionFabrique.approuvee(new LocataireId(locataire), code, DecisionFabrique.dureeMax(7,
                DecisionFabrique.AUJOURDHUI));
        regles.ajouter(regle);
        Alerte alerte = Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), new CleAlerte(new LocataireId(locataire),
                new PatientRef(usager), regle.id())), new Emission(1, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("P" + rang, rang),
                new Motif("decision.motif.duree-depassee", Map.of("molecule", "MERO", "jours", "9", "seuil", "7")),
                DecisionFabrique.SUGGESTION), AUJOURDHUI, Instant.now());
        alertes.ajouter(alerte);
        return alerte.id().valeur().toString();
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions agir(String jeton, String alerteEtAction, String version, String corps) throws Exception {
        var requete = post(ALERTES + "/" + alerteEtAction).header(HttpHeaders.AUTHORIZATION, jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps);
        return mvc.perform(version == null ? requete : requete.header(HttpHeaders.IF_MATCH, version));
    }

    @Test
    void doitListerLesAlertesParRangDePrioriteAvecLaNouveauteDuJour() throws Exception {
        // Arrange
        emise("FAIBLE", 3, patient);
        String urgente = emise("URGENTE", 1, UUID.randomUUID());

        // Act
        ResultActions reponse = lire(lecteur, ALERTES);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].id").value(urgente))
                .andExpect(jsonPath("$.elements[0].priorite.rang").value(1))
                .andExpect(jsonPath("$.elements[0].estNouvelleDuJour").value(true))
                .andExpect(jsonPath("$.elements[0].motif.code").value("decision.motif.duree-depassee"))
                .andExpect(jsonPath("$.elements[0].motif.arguments.jours").value("9"))
                .andExpect(jsonPath("$.elements[0].suggestion['fr-CA']").value("Réévaluer le traitement"))
                .andExpect(jsonPath("$.elements[0].regle.code").value("URGENTE"))
                .andExpect(jsonPath("$.elements[0].nature").value("ALERTE"))
                .andExpect(jsonPath("$.elements[0].version").value(0));
    }

    @Test
    void doitFiltrerParUsagerEtatPrioriteEtNouvellesDuJour() throws Exception {
        // Arrange
        String delUsager = emise("FAIBLE", 3, patient);
        emise("URGENTE", 1, UUID.randomUUID());

        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "?patientId=" + patient + "&etat=NOUVELLE&priorite=P3&nouvellesDuJour=true");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].id").value(delUsager));
    }

    @Test
    void doitRefuserUnEtatInconnuEnNommantLeChamp() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "?etat=ARCHIVEE");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("etat"));
    }

    @Test
    void doitBornerLaTailleDePage() throws Exception {
        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "?taille=101");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("taille"));
    }

    @Test
    void doitLireUneAlerteAvecSonEtiquette() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);

        // Act
        ResultActions reponse = lire(lecteur, ALERTES + "/" + id);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.patientId").value(patient.toString())).andExpect(jsonPath("$.etat").value("NOUVELLE"));
    }

    @Test
    void doitMarquerVueSurLaVersionLueEtRendreLaNouvelleEtiquette() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);

        // Act
        ResultActions reponse = agir(pharmacien, id + "/vue", "\"0\"", "{}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(lecteur, ALERTES + "/" + id).andExpect(jsonPath("$.etat").value("VUE"))
                .andExpect(jsonPath("$.estNouvelleDuJour").value(false));
    }

    @Test
    void doitReporterAUneDateChoisie() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);

        // Act
        ResultActions reponse = agir(pharmacien, id + "/report", "\"0\"", "{\"jusquAu\": \"" + AUJOURDHUI.plusDays(3) + "\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(lecteur, ALERTES + "/" + id).andExpect(jsonPath("$.etat").value("REPORTEE"))
                .andExpect(jsonPath("$.reporteeAu").value(AUJOURDHUI.plusDays(3).toString()));
    }

    @Test
    void doitRefuserUnReportDansLePasseEnNommantLeChamp() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);

        // Act
        ResultActions reponse = agir(pharmacien, id + "/report", "\"0\"", "{\"jusquAu\": \"" + AUJOURDHUI + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("jusquAu"))
                .andExpect(jsonPath("$.erreurs[0].code").value("decision.alerte.report-invalide"));
    }

    @Test
    void doitDeclarerImpertinenteAvecSonMotifPuisRefuserUneActionSurUneAlerteClose() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);
        agir(pharmacien, id + "/impertinence", "\"0\"", "{\"motif\": \"Prophylaxie documentée\"}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = agir(pharmacien, id + "/vue", "\"1\"", "{}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("decision.alerte.etat-incompatible"));
    }

    @Test
    void doitExigerLaVersionLue() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);

        // Act
        ResultActions reponse = agir(pharmacien, id + "/vue", null, "{}");

        // Assert
        reponse.andExpect(status().isPreconditionRequired()).andExpect(jsonPath("$.code").value("commun.conflit.version-requise"));
    }

    @Test
    void doitRefuserUneActionPrepareeSurUneVersionDepasseeEnNommantLAuteur() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);
        agir(pharmacien, id + "/vue", "\"0\"", "{}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = agir(pharmacien, id + "/report", "\"0\"", "{\"jusquAu\": \"" + AUJOURDHUI.plusDays(2) + "\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.auteur").value("Utilisateur de test"));
    }

    @Test
    void doitReserverLeTraitementALaPermissionTraiter() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);

        // Act
        ResultActions reponse = agir(lecteur, id + "/vue", "\"0\"", "{}");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitReserverLaListeALaPermissionLire() throws Exception {
        // Arrange
        String redacteur = Jetons.porteur(locataire, "decision.regles.administrer", "decision.alertes.traiter");

        // Act
        ResultActions reponse = lire(redacteur, ALERTES);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitTenirPourIntrouvableLAlerteDUnAutreTenant() throws Exception {
        // Arrange
        String id = emise("DUREE", 1, patient);

        // Act
        ResultActions reponse = agir(voisin, id + "/vue", "\"0\"", "{}");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("decision.alerte.introuvable"));
        lire(voisin, ALERTES + "/" + id).andExpect(status().isNotFound());
    }
}
