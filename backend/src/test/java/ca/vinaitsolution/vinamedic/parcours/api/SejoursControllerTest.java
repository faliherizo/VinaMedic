package ca.vinaitsolution.vinamedic.parcours.api;

import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ST-16 a de bout en bout sur PostgreSQL réel : ADT enrichis (CA-1), A08 (CA-2), traduction à la lecture et rétroactive (CA-3), liste
 * des séjours filtrée et triée par durée (CA-4), autre tenant (CA-T).
 */
class SejoursControllerTest extends IntegrationPostgres {

    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String LISTE = "/api/v1/parcours/sejours";
    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "integration.lire", "integration.administrer",
            "referentiel.lire", "referentiel.administrer", "organisation.lire", "organisation.administrer", "patient.lire",
            "patient.creer");
    private final String lectrice = Jetons.porteur(locataire, "parcours.lire", "patient.lire");
    private String installation;
    private String specialites;

    @BeforeEach
    void configurerLeTenant() throws Exception {
        envoyer(administrateur, "/api/v1/referentiels/types-identifiant", "{\"code\": \"DOSSIER\", \"libelles\": {\"fr-CA\": \"Dossier\"}, "
                + "\"portee\": \"INSTALLATION\", \"algorithmeValidation\": \"AUCUNE\", \"sensibilite\": \"MODEREE\", "
                + "\"caracteresVisibles\": 2, \"estUnique\": true, \"exigeMotifDemasquage\": false}");
        installation = idCree(envoyer(administrateur, "/api/v1/installations",
                "{\"code\": \"HULL\", \"nom\": \"Hôpital de Hull\", \"activeDu\": \"2020-01-01\"}"));
        for (String unite : new String[] {"URG", "MED"}) {
            idCree(envoyer(administrateur, "/api/v1/installations/" + installation + "/unites", "{\"code\": \"" + unite
                    + "\", \"nom\": \"" + unite + "\"}"));
        }
        idCree(envoyer(administrateur, "/api/v1/integration/connecteurs", "{\"code\": \"CLINIBASE-HULL\", \"nom\": \"ADT\", "
                + "\"systemeSource\": \"CLINIBASE\", \"installationId\": \"" + installation + "\", \"typeDossier\": \"DOSSIER\"}"));
        specialites = idCree(envoyer(administrateur, CATALOGUES, "{\"code\": \"specialite\", \"libelles\": {\"fr-CA\": \"Spécialités\"}}"));
        correspondance("MED", "MEDECINE");
        envoyer(administrateur, "/api/v1/referentiels/designations", "{\"role\": \"parcours.specialite\", \"catalogueId\": \"" + specialites
                + "\"}").andExpect(status().isNoContent());
        recevoir(clinique(Hl7Fabrique.adt("A01", "ADT-1").texte("202611020800"), "M123^Tremblay^Marie", "MED", "ORTHO"))
                .andExpect(jsonPath("$.statut").value("TRAITE"));
        recevoir(clinique(Hl7Fabrique.adt("A01", "ADT-2").identifiants("H-456^^^HULL^MR").visite("V-2002").naissance("19400510")
                .texte("202610200800").replace("||19400510|F", "||19400510|M"), "M777^Martin^Paul", "CHIR", "PNEU")).andExpect(jsonPath("$.statut").value("TRAITE"));
        recevoir(Hl7Fabrique.adt("A03", "ADT-3").identifiants("H-456^^^HULL^MR").visite("V-2002").texte("202610230800"))
                .andExpect(jsonPath("$.statut").value("TRAITE"));
    }

    @Test
    void doitAfficherLeContexteCliniqueTraduitSurLaFiche() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, "/api/v1/patients/" + patient("V-1001") + "/sejours");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].clinique.medecinTraitant.code").value("M123"))
                .andExpect(jsonPath("$[0].clinique.medecinTraitant.nom").value("Marie Tremblay"))
                .andExpect(jsonPath("$[0].clinique.specialite.libelles.fr-CA").value("MEDECINE"))
                .andExpect(jsonPath("$[0].clinique.raisonAdmission.code").value("ORTHO"))
                .andExpect(jsonPath("$[0].clinique.diagnostic.code").value("A41.9"));
    }

    @Test
    void doitTraduireRetroactivementUnCodeQuandSaCorrespondanceArrive() throws Exception {
        // Arrange
        lire(lectrice, "/api/v1/patients/" + patient("V-2002") + "/sejours").andExpect(jsonPath("$[0].clinique.specialite.code").value("CHIR"))
                .andExpect(jsonPath("$[0].clinique.specialite.libelles").isEmpty());

        // Act
        correspondance("CHIR", "CHIRURGIE");

        // Assert
        lire(lectrice, "/api/v1/patients/" + patient("V-2002") + "/sejours")
                .andExpect(jsonPath("$[0].clinique.specialite.libelles.fr-CA").value("CHIRURGIE"));
    }

    @Test
    void doitCompleterLeSejourParUnA08() throws Exception {
        // Act
        ResultActions reponse = recevoir(clinique(Hl7Fabrique.adt("A08", "ADT-4").texte("202611030900"), "M999^Gagnon^Luc", "", "ORTHO"));

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("TRAITE"));
        lire(lectrice, "/api/v1/patients/" + patient("V-1001") + "/sejours")
                .andExpect(jsonPath("$[0].clinique.medecinTraitant.code").value("M999"))
                .andExpect(jsonPath("$[0].clinique.specialite.code").value("MED"));
    }

    @Test
    void doitLaisserSansEffetUnA08SansContexteClinique() throws Exception {
        // Act
        ResultActions reponse = recevoir(Hl7Fabrique.adt("A08", "ADT-5").texte("202611030900"));

        // Assert
        reponse.andExpect(jsonPath("$.statut").value("SANS_EFFET"));
    }

    @Test
    void doitFiltrerEtTrierLaListeParDuree() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&dureeMin=2"
                + "&tri=-duree");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].numeroVisite").value("V-1001"))
                .andExpect(jsonPath("$.elements[1].numeroVisite").value("V-2002"))
                .andExpect(jsonPath("$.elements[1].dureeJours").value(3))
                .andExpect(jsonPath("$.elements[0].clinique.diagnostic").doesNotExist());
    }

    /** VM-20 : un séjour dont l'admission est annulée (A11) disparaît de la liste de l'installation. */
    @Test
    void doitRetirerDeLaListeLeSejourDontLAdmissionEstAnnulee() throws Exception {
        // Arrange
        recevoir(Hl7Fabrique.adt("A11", "ADT-11").texte("202611021000"));

        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30");

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(1))).andExpect(jsonPath("$.elements[0].numeroVisite").value("V-2002"));
    }

    @Test
    void doitFiltrerParSpecialite() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&specialite=MED");

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(1))).andExpect(jsonPath("$.elements[0].numeroVisite").value("V-1001"));
    }

    @Test
    void doitFiltrerParRaisonDAdmission() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&raison=PNEU");

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(1))).andExpect(jsonPath("$.elements[0].numeroVisite").value("V-2002"))
                .andExpect(jsonPath("$.elements[0].clinique.raisonAdmission.code").value("PNEU"));
    }

    @ParameterizedTest
    @CsvSource({"CHIR,1", "MED,0"})
    void doitCombinerLaRaisonEtLaSpecialiteParEt(String specialite, int attendus) throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&raison=PNEU"
                + "&specialite=" + specialite);

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(attendus)));
    }

    @Test
    void doitRefuserUneRaisonPlusLongueQueLaColonneEnNommantLeParametre() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&raison="
                + "R".repeat(21));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("raison"))
                .andExpect(jsonPath("$.erreurs[0].code").value("parcours.sejour.raison-trop-longue"));
    }

    @ParameterizedTest
    @CsvSource({"raison,V-1001,V-2002", "-raison,V-2002,V-1001"})
    void doitTrierParRaisonDAdmission(String tri, String premiere, String seconde) throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&tri=" + tri);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[0].numeroVisite").value(premiere))
                .andExpect(jsonPath("$.elements[1].numeroVisite").value(seconde));
    }

    @Test
    void doitFiltrerParMedecinEtDureeMaximale() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&dureeMax=5"
                + "&medecin=M777&tri=specialite");

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(1))).andExpect(jsonPath("$.elements[0].numeroVisite").value("V-2002"));
    }

    @Test
    void doitFiltrerParAgeALAdmissionEtExposerLeProfilSansNaissance() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&ageMin=65");

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(1))).andExpect(jsonPath("$.elements[0].numeroVisite").value("V-2002"))
                .andExpect(jsonPath("$.elements[0].profil.age").value(86)).andExpect(jsonPath("$.elements[0].profil.sexe").value("M"))
                .andExpect(jsonPath("$.elements[0].profil.naissance").doesNotExist());
    }

    @Test
    void doitFiltrerParSexeEtAgeMaximal() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&sexe=F&ageMax=64");

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(1))).andExpect(jsonPath("$.elements[0].numeroVisite").value("V-1001"))
                .andExpect(jsonPath("$.elements[0].profil.age").value(41));
    }

    @Test
    void doitTrierParAgeDecroissant() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&tri=-age");

        // Assert
        reponse.andExpect(jsonPath("$.elements[0].numeroVisite").value("V-2002")).andExpect(jsonPath("$.elements[1].numeroVisite").value("V-1001"));
    }

    @Test
    void doitRefuserDesAgesInverses() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&ageMin=70&ageMax=60");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("age"))
                .andExpect(jsonPath("$.erreurs[0].code").value("parcours.sejours.age-invalide"));
    }

    @Test
    void doitRefuserUnePeriodeTropLongue() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2025-01-01&fin=2026-11-30");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("periode"));
    }

    @Test
    void doitRefuserUnTriInconnu() throws Exception {
        // Act
        ResultActions reponse = lire(lectrice, LISTE + "?installationId=" + installation + "&debut=2026-10-01&fin=2026-11-30&tri=nom");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("tri"));
    }

    @Test
    void doitTaireLesSejoursDUnPatientDUnAutreTenant() throws Exception {
        // Arrange
        String patientAilleurs = patient("V-1001");

        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), "parcours.lire"), "/api/v1/patients/" + patientAilleurs + "/sejours");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("parcours.patient-introuvable"));
    }

    @Test
    void doitNeRienMontrerAUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), "parcours.lire"), LISTE + "?installationId=" + installation
                + "&debut=2026-10-01&fin=2026-11-30");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    private void correspondance(String codeSource, String code) throws Exception {
        String valeur = idCree(envoyer(administrateur, CATALOGUES + "/" + specialites + "/valeurs", "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"ordre\": 1, \"effetDu\": \"2020-01-01\"}"));
        idCree(envoyer(administrateur, CATALOGUES + "/" + specialites + "/correspondances", "{\"systemeSource\": \"CLINIBASE\", "
                + "\"codeSource\": \"" + codeSource + "\", \"valeurId\": \"" + valeur + "\", \"effetDu\": \"2020-01-01\"}"));
    }

    private String patient(String visite) {
        return proprietaire().sql("SELECT patient_id::text FROM parcours.sejour WHERE locataire_id = :locataire AND numero_visite = :visite")
                .param("locataire", locataire).param("visite", visite).query(String.class).single();
    }

    /** ADT enrichi : PV1-7 (médecin), PV1-10 (spécialité, vide : absente), PV2-3 (raison), DG1 de type A. */
    private static String clinique(String brut, String medecin, String specialite, String raison) {
        return Arrays.stream(brut.split("\\r")).map(segment -> {
            if (!segment.startsWith("PV1|")) {
                return segment;
            }
            String[] champs = segment.split("\\|", -1);
            champs[7] = medecin;
            champs[10] = specialite;
            return String.join("|", champs);
        }).collect(Collectors.joining("\r")) + "\rPV2|||" + raison + "^Raison\rDG1|1||A41.9^Sepsis^I10C|||A";
    }

    private ResultActions recevoir(String contenu) throws Exception {
        return mvc.perform(post("/api/v1/integration/connecteurs/CLINIBASE-HULL/messages")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "integration.recevoir"))
                .contentType(MediaType.TEXT_PLAIN).content(contenu));
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String jeton, String chemin, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
