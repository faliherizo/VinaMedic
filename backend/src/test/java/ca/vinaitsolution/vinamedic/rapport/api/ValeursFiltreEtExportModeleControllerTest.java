package ca.vinaitsolution.vinamedic.rapport.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.DonneesInterventionEssai;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * VM-15b sur PostgreSQL réel : valeurs proposées aux filtres des rapports, lues aux ports publiés des modules propriétaires
 * (organisation, pharmacie, laboratoire et référentiel, decision, intervention) ; export d'un rapport préconfiguré dont la période est
 * résolue par le serveur.
 */
class ValeursFiltreEtExportModeleControllerTest extends IntegrationPostgres {

    private static final String FILTRES = "/api/v1/rapport/filtres/";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "rapport.executer", "rapport.modeles.administrer",
            "organisation.lire", "organisation.administrer", "pharmacie.lire", "pharmacie.administrer", "referentiel.lire",
            "referentiel.administrer", "laboratoire.lire", "laboratoire.administrer");
    private final String lecteur = Jetons.porteur(locataire, "rapport.executer");

    @Autowired
    private RegleRepository regles;

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }

    private String cree(String chemin, String corps) throws Exception {
        return JsonPath.read(envoyer(chemin, corps).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions valeurs(String jeton, String filtre) throws Exception {
        return mvc.perform(get(FILTRES + filtre + "/valeurs").header(HttpHeaders.AUTHORIZATION, jeton));
    }

    @Test
    void doitProposerLesInstallationsEtLesUnitesPrecedeesDeLeurInstallation() throws Exception {
        // Arrange
        String hull = cree("/api/v1/installations", "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": \"2020-01-01\"}");
        String urgence = cree("/api/v1/installations/" + hull + "/unites", "{\"code\": \"URG\", \"nom\": \"Urgence\"}");

        // Act
        ResultActions installations = valeurs(lecteur, "installations");

        // Assert
        installations.andExpect(status().isOk()).andExpect(jsonPath("$[0].valeur").value(hull))
                .andExpect(jsonPath("$[0].libelles['fr-CA']").value("Hôpital de Hull"));
        valeurs(lecteur, "unites").andExpect(jsonPath("$[0].valeur").value(urgence))
                .andExpect(jsonPath("$[0].libelles['fr-CA']").value("Hôpital de Hull — Urgence"));
    }

    @Test
    void doitProposerLesMoleculesParCodeEtLeursClassesAtcDistinctes() throws Exception {
        // Arrange
        cree("/api/v1/pharmacie/antimicrobiens", "{\"code\": \"MERO\", \"libelles\": {\"fr-CA\": \"Méropénem\"}, \"abreviation\": \"MEM\", "
                + "\"codeAtc\": \"J01DH02\"}");
        cree("/api/v1/pharmacie/antimicrobiens", "{\"code\": \"IMI\", \"libelles\": {\"fr-CA\": \"Imipénem\"}, \"abreviation\": \"IPM\", "
                + "\"codeAtc\": \"J01DH51\"}");

        // Act
        ResultActions molecules = valeurs(lecteur, "molecules");

        // Assert
        molecules.andExpect(status().isOk()).andExpect(jsonPath("$[*].valeur", contains("IMI", "MERO")))
                .andExpect(jsonPath("$[1].libelles['fr-CA']").value("Méropénem (MEM)"));
        valeurs(lecteur, "classesAtc").andExpect(jsonPath("$[*].valeur", contains("J01DH")));
        valeurs(lecteur, "antimicrobiens").andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void doitProposerLesOrganismesPuisLesAnalysesDEvenementDesigneesAuxEvenements() throws Exception {
        // Arrange
        String specimens = cree("/api/v1/referentiels/catalogues", "{\"code\": \"type-specimen\", \"libelles\": {\"fr-CA\": \"Spécimens\"}}");
        String organismes = cree("/api/v1/referentiels/catalogues", "{\"code\": \"organisme\", \"libelles\": {\"fr-CA\": \"Organismes\"}}");
        String cdiff = cree("/api/v1/referentiels/catalogues/" + organismes + "/valeurs", "{\"code\": \"CDIFF\", \"libelles\": "
                + "{\"fr-CA\": \"Clostridioides difficile\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}");
        envoyer("/api/v1/laboratoire/parametres", "{\"catalogueSpecimensId\": \"" + specimens + "\", \"catalogueOrganismesId\": \""
                + organismes + "\", \"codesObservationOrganisme\": [\"11475-1\"]}").andExpect(status().isNoContent());

        String analyses = cree("/api/v1/referentiels/catalogues", "{\"code\": \"analyse-evenement\", \"libelles\": {\"fr-CA\": \"Analyses\"}}");
        String toxine = cree("/api/v1/referentiels/catalogues/" + analyses + "/valeurs", "{\"code\": \"CDT\", \"libelles\": "
                + "{\"fr-CA\": \"Toxine de C. difficile\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}");
        envoyer("/api/v1/referentiels/designations", "{\"role\": \"laboratoire.analyses-evenement\", \"catalogueId\": \"" + analyses
                + "\"}").andExpect(status().isNoContent());

        // Act
        ResultActions evenements = valeurs(lecteur, "evenements");

        // Assert
        evenements.andExpect(status().isOk()).andExpect(jsonPath("$[*].valeur", contains(cdiff, toxine)))
                .andExpect(jsonPath("$[0].libelles['fr-CA']").value("Clostridioides difficile"))
                .andExpect(jsonPath("$[1].libelles['fr-CA']").value("Toxine de C. difficile"));
        valeurs(lecteur, "organismes").andExpect(jsonPath("$[*].valeur", contains(cdiff)));
    }

    @Test
    void doitNeProposerAucunOrganismeSansCatalogueDesigne() throws Exception {
        // Act
        ResultActions organismes = valeurs(lecteur, "organismes");

        // Assert
        organismes.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitProposerLesReglesEtLesTypesDInterventionEnVigueur() throws Exception {
        // Arrange
        regles.ajouter(DecisionFabrique.approuvee(new LocataireId(locataire), "DUREE",
                DecisionFabrique.dureeMax(7, DecisionFabrique.AUJOURDHUI)));
        new DonneesInterventionEssai(proprietaire(), locataire).catalogues();

        // Act
        ResultActions types = valeurs(lecteur, "types");

        // Assert
        types.andExpect(status().isOk()).andExpect(jsonPath("$[*].valeur", contains("DESESCALADE", "ARRET")));
        valeurs(lecteur, "regles").andExpect(jsonPath("$[*].valeur", contains("DUREE")));
    }

    @Test
    void doitProposerLesMedecinsPrescripteursDuTenant() throws Exception {
        // Act
        ResultActions medecins = valeurs(lecteur, "medecins");

        // Assert
        medecins.andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
    }

    @Test
    void doitRefuserUnFiltreInconnu() throws Exception {
        // Act
        ResultActions inconnu = valeurs(lecteur, "prescripteursExternes");

        // Assert
        inconnu.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("filtre"))
                .andExpect(jsonPath("$.erreurs[0].code").value("rapport.filtre.inconnu"));
    }

    @Test
    void doitReserverLesValeursAuxPersonnesQuiProduisentDesRapports() throws Exception {
        // Act
        ResultActions refus = valeurs(Jetons.porteur(locataire, "intervention.lire"), "installations");

        // Assert
        refus.andExpect(status().isForbidden());
    }

    @Test
    void doitExporterUnRapportPreconfigureSurLaPeriodeResolueParLeServeur() throws Exception {
        // Arrange
        new DonneesInterventionEssai(proprietaire(), locataire).catalogues();
        String chemin = envoyer("/api/v1/rapport/modeles", "{\"code\": \"INTERV-30J\", \"libelles\": {\"fr-CA\": \"Interventions\"}, "
                + "\"type\": \"INTERVENTIONS\", \"filtres\": {}, \"joursGlissants\": 30}").andExpect(status().isCreated()).andReturn()
                .getResponse().getHeader(HttpHeaders.LOCATION);

        // Act
        ResultActions csv = mvc.perform(get(chemin + "/export").param("format", "csv").header(HttpHeaders.AUTHORIZATION, lecteur));

        // Assert
        csv.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("attachment; filename=\"rapport-interventions-")))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));
    }

    @Test
    void doitTenirPourIntrouvableLeModeleDUnAutreTenantALExport() throws Exception {
        // Act
        ResultActions absent = mvc.perform(get("/api/v1/rapport/modeles/" + UUID.randomUUID() + "/export").param("format", "csv")
                .header(HttpHeaders.AUTHORIZATION, lecteur));

        // Assert
        absent.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("rapport.modele.introuvable"));
    }

    @Test
    void doitRefuserUnFormatInconnuALExportDUnModele() throws Exception {
        // Act
        ResultActions inconnu = mvc.perform(get("/api/v1/rapport/modeles/" + UUID.randomUUID() + "/export").param("format", "docx")
                .header(HttpHeaders.AUTHORIZATION, lecteur));

        // Assert
        inconnu.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("rapport.format.inconnu"));
    }

    @Test
    void doitReserverLExportDUnModeleALaProductionDeRapports() throws Exception {
        // Act
        ResultActions refus = mvc.perform(get("/api/v1/rapport/modeles/" + UUID.randomUUID() + "/export").param("format", "csv")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "rapport.modeles.administrer")));

        // Assert
        refus.andExpect(status().isForbidden());
    }
}
