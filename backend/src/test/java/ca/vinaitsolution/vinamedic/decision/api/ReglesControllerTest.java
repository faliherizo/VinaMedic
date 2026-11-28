package ca.vinaitsolution.vinamedic.decision.api;

import ca.vinaitsolution.vinamedic.decision.infrastructure.DonneesCliniquesEssai;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-10 sur PostgreSQL réel, règles de dépistage (CA-1, CA-2, CA-7) : création d'une règle et de son brouillon, 400 nommant le
 * paramètre, quatre yeux (approbation par une autre personne, permission distincte), refus motivé, verrou optimiste (428, 409),
 * 404 inter-tenant, stratégies et échelle de priorité.
 */
class ReglesControllerTest extends IntegrationPostgres {

    private static final String REGLES = "/api/v1/decision/regles";
    private static final LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));

    private final UUID locataire = UUID.randomUUID();
    private final String redacteur = Jetons.porteur(locataire, "decision.regles.administrer");
    private final String approbateur = Jetons.porteur(locataire, "decision.regles.approuver");
    private final String lecteurAlertes = Jetons.porteur(locataire, "decision.alertes.lire");
    private final String voisin = Jetons.porteur(UUID.randomUUID(), "decision.regles.administrer", "decision.regles.approuver");

    @BeforeEach
    void preparer() {
        Jetons.inscrire(locataire);
        DonneesCliniquesEssai donnees = new DonneesCliniquesEssai(locataire);
        donnees.echelle();
        donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI, null);
    }

    private static String regle(String code, String parametres, String priorite) {
        return "{\"code\": \"" + code + "\", \"libelles\": {\"fr-CA\": \"Durée des carbapénèmes\", \"en-CA\": \"Carbapenem duration\"}, "
                + "\"strategie\": \"DUREE_DEPASSEE\", \"parametres\": " + parametres + ", \"priorite\": \"" + priorite + "\", "
                + "\"effetDu\": \"" + AUJOURDHUI + "\", \"suggestion\": {\"fr-CA\": \"Réévaluer\"}, \"delaiRearmementJours\": 7}";
    }

    private static String version(String dureeMax) {
        return "{\"strategie\": \"DUREE_DEPASSEE\", \"parametres\": {\"dureeMaxJours\": \"" + dureeMax + "\"}, "
                + "\"priorite\": \"FAIBLE\", \"effetDu\": \"" + AUJOURDHUI + "\", \"suggestion\": {\"fr-CA\": \"Réévaluer\"}, "
                + "\"delaiRearmementJours\": 3}";
    }

    private ResultActions envoyer(String jeton, MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private String creee() throws Exception {
        String corps = envoyer(redacteur, post(REGLES), regle("DUREE-CARBA", "{\"dureeMaxJours\": \"7\", \"molecules\": \"MERO\"}",
                "URGENTE")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(corps, "$.id");
    }

    private ResultActions approuver(String jeton, String id, int numero, String version) throws Exception {
        return mvc.perform(post(REGLES + "/" + id + "/versions/" + numero + "/approbation").header(HttpHeaders.AUTHORIZATION, jeton)
                .header(HttpHeaders.IF_MATCH, version));
    }

    @Test
    void doitCreerUneRegleEtSonBrouillonPuisLaRelireAvecSonEtiquette() throws Exception {
        // Arrange
        String id = creee();

        // Act
        ResultActions reponse = lire(approbateur, REGLES + "/" + id);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.code").value("DUREE-CARBA"))
                .andExpect(jsonPath("$.versions[0].statut").value("BROUILLON"))
                .andExpect(jsonPath("$.versions[0].parametres.molecules").value("MERO"))
                .andExpect(jsonPath("$.versions[0].redigePar").value("Utilisateur de test"))
                .andExpect(jsonPath("$.versions[0].estEnVigueur").value(false));
    }

    @Test
    void doitRendreLEmplacementEtLEtiquetteDeLaRegleCreee() throws Exception {
        // Act
        ResultActions reponse = envoyer(redacteur, post(REGLES), regle("DUREE", "{\"dureeMaxJours\": \"7\"}", "URGENTE"));

        // Assert
        String id = JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, REGLES + "/" + id))
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""));
    }

    @Test
    void doitRefuserUnSeuilHorsBornesEnNommantLeParametre() throws Exception {
        // Act
        ResultActions reponse = envoyer(redacteur, post(REGLES), regle("DUREE", "{\"dureeMaxJours\": \"365\"}", "URGENTE"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("parametres.dureeMaxJours"))
                .andExpect(jsonPath("$.erreurs[0].code").value("decision.parametre.hors-bornes"));
    }

    @Test
    void doitRefuserUneMoleculeInconnueEtUnePrioriteHorsEchelle() throws Exception {
        // Act
        ResultActions reponse = envoyer(redacteur, post(REGLES), regle("DUREE", "{\"dureeMaxJours\": \"7\", \"molecules\": \"XYZ\"}",
                "INCONNUE"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("parametres.molecules"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("priorite"));
    }

    @Test
    void doitRefuserUnCodeDejaUtiliseDansLeTenant() throws Exception {
        // Arrange
        creee();

        // Act
        ResultActions reponse = envoyer(redacteur, post(REGLES), regle("DUREE-CARBA", "{\"dureeMaxJours\": \"7\"}", "URGENTE"));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("decision.regle.code-deja-utilise"));
    }

    @Test
    void doitRefuserLApprobationParLAuteurDuBrouillon() throws Exception {
        // Arrange
        String id = creee();
        String auteurEtApprobateur = Jetons.porteur(locataire, "decision.regles.approuver", "decision.regles.administrer");
        String autre = JsonPath.read(envoyer(auteurEtApprobateur, post(REGLES), regle("AUTRE", "{\"dureeMaxJours\": \"7\"}",
                "URGENTE")).andReturn().getResponse().getContentAsString(), "$.id");

        // Act
        ResultActions reponse = approuver(auteurEtApprobateur, autre, 1, "\"0\"");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("decision.regle.approbation-par-l-auteur"));
        lire(approbateur, REGLES + "/" + id).andExpect(status().isOk());
    }

    @Test
    void doitReserverLApprobationALaPermissionApprouver() throws Exception {
        // Arrange
        String id = creee();

        // Act
        ResultActions reponse = approuver(redacteur, id, 1, "\"0\"");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitApprouverPuisMettreLaVersionEnVigueurEtRedigerUnNouveauSeuil() throws Exception {
        // Arrange
        String id = creee();
        approuver(approbateur, id, 1, "\"0\"").andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions reponse = envoyer(redacteur, post(REGLES + "/" + id + "/versions").header(HttpHeaders.IF_MATCH, "\"1\""),
                version("5"));

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(jsonPath("$.numero").value(2))
                .andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
        lire(redacteur, REGLES).andExpect(jsonPath("$.elements[0].versions[0].estEnVigueur").value(true))
                .andExpect(jsonPath("$.elements[0].versions[0].decidePar").value("Utilisateur de test"))
                .andExpect(jsonPath("$.elements[0].versions[1].statut").value("BROUILLON"));
    }

    @Test
    void doitRefuserUnBrouillonAvecSonMotif() throws Exception {
        // Arrange
        String id = creee();

        // Act
        ResultActions reponse = envoyer(approbateur, post(REGLES + "/" + id + "/versions/1/refus").header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"motif\": \"Seuil à revoir\"}");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(approbateur, REGLES + "/" + id).andExpect(jsonPath("$.versions[0].statut").value("REFUSEE"))
                .andExpect(jsonPath("$.versions[0].motifRefus").value("Seuil à revoir"));
    }

    @Test
    void doitExigerLaVersionLueAvantDeRediger() throws Exception {
        // Arrange
        String id = creee();

        // Act
        ResultActions reponse = envoyer(redacteur, post(REGLES + "/" + id + "/versions"), version("5"));

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUneApprobationSurUneVersionDepassee() throws Exception {
        // Arrange
        String id = creee();
        approuver(approbateur, id, 1, "\"0\"").andExpect(status().isNoContent());
        envoyer(redacteur, post(REGLES + "/" + id + "/versions").header(HttpHeaders.IF_MATCH, "\"1\""), version("5"));

        // Act
        ResultActions reponse = approuver(approbateur, id, 2, "\"1\"");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.auteur").value("Utilisateur de test"));
    }

    @Test
    void doitTenirPourIntrouvableLaRegleDUnAutreTenant() throws Exception {
        // Arrange
        String id = creee();

        // Act
        ResultActions reponse = lire(voisin, REGLES + "/" + id);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("decision.regle.introuvable"));
    }

    @Test
    void doitLivrerLesStrategiesEtLeursParametres() throws Exception {
        // Act
        ResultActions reponse = lire(redacteur, "/api/v1/decision/strategies");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].code").value("DUREE_DEPASSEE"))
                .andExpect(jsonPath("$[0].parametres[2].nom").value("dureeMaxJours"))
                .andExpect(jsonPath("$[0].parametres[2].maximum").value(90))
                .andExpect(jsonPath("$[4].nature").value("AVERTISSEMENT"));
    }

    @Test
    void doitLivrerLEchelleDePrioriteALaLectureDesAlertes() throws Exception {
        // Act
        ResultActions reponse = lire(lecteurAlertes, "/api/v1/decision/priorites");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].code").value("URGENTE"))
                .andExpect(jsonPath("$[0].rang").value(1)).andExpect(jsonPath("$[1].libelles['fr-CA']").value("Faible"));
    }

    @Test
    void doitReserverLesReglesAuxPermissionsDesRegles() throws Exception {
        // Act
        ResultActions reponse = lire(lecteurAlertes, REGLES);

        // Assert
        reponse.andExpect(status().isForbidden());
    }
}
