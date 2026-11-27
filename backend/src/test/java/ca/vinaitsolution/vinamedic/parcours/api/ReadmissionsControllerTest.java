package ca.vinaitsolution.vinamedic.parcours.api;

import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ST-18 de bout en bout sur PostgreSQL réel : séjours reçus par ADT dans deux installations ; un patient réadmis à Gatineau 12 jours après
 * sa sortie de Hull, un autre réadmis à Hull 45 jours plus tard (CA-1, CA-2), période vide (CA-3), refus (CA-4), permission, CA-T.
 */
class ReadmissionsControllerTest extends IntegrationPostgres {

    private static final String READMISSIONS = "/api/v1/parcours/readmissions";
    private static final String NOVEMBRE = "&debut=2026-11-01&fin=2026-11-30";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "referentiel.administrer", "organisation.lire", "organisation.administrer",
            "integration.administrer", "integration.lire", "parcours.lire");
    private final String moteur = Jetons.porteur(locataire, "integration.recevoir");
    private final String lectrice = Jetons.porteur(locataire, "parcours.lire");
    private String hull;
    private String gatineau;

    @BeforeEach
    void configurerLeTenant() throws Exception {
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, \"portee\": \"INSTALLATION\", "
                + "\"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 2, \"estUnique\": true, "
                + "\"exigeMotifDemasquage\": false}");
        envoyer("/api/v1/referentiels/types-identifiant", "{\"code\": \"NAM\", \"libelles\": {\"fr-CA\": \"NAM\"}, \"portee\": \"LOCATAIRE\", "
                + "\"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", \"caracteresVisibles\": 4, \"estUnique\": false, "
                + "\"exigeMotifDemasquage\": false}");
        hull = installation("HULL");
        gatineau = installation("GATINEAU");
        recevoir("HULL", Hl7Fabrique.adt("A01", "P1-ADM").texte("202611020800"));
        recevoir("HULL", Hl7Fabrique.adt("A03", "P1-SOR").texte("202611051000"));
        recevoir("GATINEAU", Hl7Fabrique.adt("A01", "P1-RE").identifiants("G-1^^^GATINEAU^MR~TREJ85041299^^^RAMQ^JHN").visite("V-G1")
                .texte("202611170800"));
        Hl7Fabrique secondPatient = Hl7Fabrique.adt("A01", "P2-ADM").identifiants("H-456^^^HULL^MR~LAVM90010199^^^RAMQ^JHN").visite("V-2002");
        recevoir("HULL", secondPatient.texte("202611030800"));
        recevoir("HULL", Hl7Fabrique.adt("A03", "P2-SOR").identifiants("H-456^^^HULL^MR~LAVM90010199^^^RAMQ^JHN").visite("V-2002")
                .texte("202611081000"));
        recevoir("HULL", Hl7Fabrique.adt("A01", "P2-RE").identifiants("H-456^^^HULL^MR~LAVM90010199^^^RAMQ^JHN").visite("V-2003")
                .texte("202612230800"));
    }

    @Test
    void doitCompterUneReadmissionATrenteJoursSurDeuxSejoursIndex() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, READMISSIONS + "?installationId=" + hull + NOVEMBRE);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.sejoursIndex").value(2)).andExpect(jsonPath("$.readmissions").value(1))
                .andExpect(jsonPath("$.taux").value(50.0)).andExpect(jsonPath("$.delaiJours").value(30))
                .andExpect(jsonPath("$.elements[0].visiteIndex").value("V-1001")).andExpect(jsonPath("$.elements[0].installationReadmission").value(gatineau))
                .andExpect(jsonPath("$.elements[0].joursEcart").value(12)).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitTaireLeLieuDUneReadmissionDansUneInstallationHorsDeLaPortee() throws Exception {
        // Arrange
        String lectriceDeHull = Jetons.porteurLimite(locataire, UUID.fromString(hull), "parcours.lire");

        // Act
        ResultActions reponse = lire(lectriceDeHull, READMISSIONS + "?installationId=" + hull + NOVEMBRE);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.readmissions").value(1)).andExpect(jsonPath("$.taux").value(50.0))
                .andExpect(jsonPath("$.elements[0].joursEcart").value(12))
                .andExpect(jsonPath("$.elements[0].installationReadmission").doesNotExist())
                .andExpect(jsonPath("$.elements[0].sejourReadmission").doesNotExist());
    }

    @Test
    void doitCompterLaReadmissionTardiveAvecUnDelaiDeSoixanteJours() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, READMISSIONS + "?installationId=" + hull + NOVEMBRE + "&delaiJours=60");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.readmissions").value(2)).andExpect(jsonPath("$.taux").value(100.0));
    }

    @Test
    void doitLaisserLeTauxAbsentSansSejourSortiDansLaPeriode() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, READMISSIONS + "?installationId=" + hull + "&debut=2026-01-01&fin=2026-01-31");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.sejoursIndex").value(0)).andExpect(jsonPath("$.taux").doesNotExist());
    }

    @Test
    void doitRefuserUnDelaiNul() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, READMISSIONS + "?installationId=" + hull + NOVEMBRE + "&delaiJours=0");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("delaiJours"));
    }

    @Test
    void doitExigerLaPermissionDeLecture() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(locataire, "patient.lire"), READMISSIONS + "?installationId=" + hull + NOVEMBRE);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitNeRienCompterDansUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), "parcours.lire"), READMISSIONS + "?installationId=" + hull + NOVEMBRE);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.sejoursIndex").value(0)).andExpect(jsonPath("$.readmissions").value(0));
    }

    private String installation(String code) throws Exception {
        String id = JsonPath.read(envoyer("/api/v1/installations", "{\"code\": \"" + code + "\", \"nom\": \"" + code + "\", \"activeDu\": \"2020-01-01\"}")
                .andReturn().getResponse().getContentAsString(), "$.id");
        envoyer("/api/v1/installations/" + id + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}");
        envoyer("/api/v1/integration/connecteurs", "{\"code\": \"CLINIBASE-" + code + "\", \"nom\": \"Clinibase\", \"systemeSource\": \"CLINIBASE\", "
                + "\"installationId\": \"" + id + "\", \"typeDossier\": \"DOSSIER\", \"typeProvincial\": \"NAM\"}");
        return id;
    }

    private void recevoir(String installation, String message) throws Exception {
        mvc.perform(post("/api/v1/integration/connecteurs/CLINIBASE-" + installation + "/messages").header(HttpHeaders.AUTHORIZATION, moteur)
                .contentType(MediaType.TEXT_PLAIN).content(message)).andExpect(jsonPath("$.statut").value("TRAITE"));
    }

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated());
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
