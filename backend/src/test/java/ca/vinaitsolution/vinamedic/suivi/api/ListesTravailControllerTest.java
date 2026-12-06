package ca.vinaitsolution.vinamedic.suivi.api;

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
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Listes de travail contre PostgreSQL réel (VM-09, CA-1 à CA-6, CA-8, CA-9) : création, composition depuis l'ADT et les alertes,
 * ajout, retrait, annotation concurrente, tri, pagination, export Excel, portée d'installation, tenant étanche, permission.
 */
class ListesTravailControllerTest extends IntegrationPostgres {

    private static final String LISTES = "/api/v1/listes-travail";
    private static final String GERER = "suivi.listes-travail.gerer";

    private final UUID locataire = UUID.randomUUID();
    private final UUID installation = UUID.randomUUID();
    private final UUID autreInstallation = UUID.randomUUID();
    private final UUID unite = UUID.randomUUID();
    private final String pharmacienne = Jetons.porteur(locataire, GERER);

    @Autowired
    private SejourRepository sejours;

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    @BeforeEach
    void preparerLaStructure() {
        installation(installation, "Hôpital de Sept-Îles");
        installation(autreInstallation, "CLSC de Baie-Comeau");
        proprietaire().sql("INSERT INTO organisation.unite (locataire_id, id, installation_id, code, nom) VALUES (?, ?, ?, 'MED-4E', "
                + "'Médecine 4e est')").params(locataire, unite, installation).update();
    }

    @Test
    void doitComposerLaListeDUneUniteAvecLesAjoutsSansLesRetraits() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Médecine 4e est\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        UUID enAlerte = admettre(unite, "2026-11-10T09:00", "F", 82);
        UUID retire = admettre(unite, "2026-11-11T09:00", "M", 60);
        UUID ajoute = admettre(UUID.randomUUID(), "2026-11-01T09:00", "M", 50);
        alerter(enAlerte, 1);
        ecrire(post(LISTES + "/" + liste + "/usagers"), null, "{\"patientId\":\"" + retire + "\",\"estRetire\":true}")
                .andExpect(status().isCreated());
        ecrire(post(LISTES + "/" + liste + "/usagers"), null, "{\"patientId\":\"" + ajoute + "\",\"annotation\":\"Relais oral ?\"}")
                .andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""));

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[*].patientId", contains(enAlerte.toString(), ajoute.toString())))
                .andExpect(jsonPath("$.elements[0].origine").value("PORTEE"))
                .andExpect(jsonPath("$.elements[0].alertes.ouvertes").value(1))
                .andExpect(jsonPath("$.elements[0].alertes.prioriteCode").value("P1"))
                .andExpect(jsonPath("$.elements[0].alertes.prioriteRang").value(1))
                .andExpect(jsonPath("$.elements[0].sejour.uniteId").value(unite.toString()))
                .andExpect(jsonPath("$.elements[0].sejour.installationId").value(installation.toString()))
                .andExpect(jsonPath("$.elements[0].sejour.admisLe").value("2026-11-10T09:00:00"))
                .andExpect(jsonPath("$.elements[0].sejour.specialite.code").value("MED"))
                .andExpect(jsonPath("$.elements[0].sejour.motif.code").value("PNEU"))
                .andExpect(jsonPath("$.elements[0].sejour.medecin.nom").value("Dre Fictive"))
                .andExpect(jsonPath("$.elements[0].sejour.sexe").value("F"))
                .andExpect(jsonPath("$.elements[0].sejour.age").value(82))
                .andExpect(jsonPath("$.elements[0].entree").doesNotExist())
                .andExpect(jsonPath("$.elements[1].origine").value("AJOUTE"))
                .andExpect(jsonPath("$.elements[1].entree.annotation").value("Relais oral ?"))
                .andExpect(jsonPath("$.elements[1].entree.version").value(0))
                .andExpect(jsonPath("$.elements[1].alertes.ouvertes").value(0));
    }

    @Test
    void doitTrierParAgeDescendantEtPaginer() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Tri\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        admettre(unite, "2026-11-10T09:00", "M", 40);
        UUID age = admettre(unite, "2026-11-10T10:00", "F", 91);

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?tri=AGE&ordre=desc&page=1&taille=1");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.elements[*].patientId", contains(age.toString())));
    }

    @Test
    void doitRefuserUnTriInconnuEnNommantLeParametre() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Tri inconnu\",\"nature\":\"PERSONNELLE\"}");

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?tri=NOM");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("tri"))
                .andExpect(jsonPath("$.erreurs[0].code").value("suivi.liste-travail.tri-invalide"));
    }

    @ParameterizedTest
    @CsvSource({"PNEU,2", "IC,0"})
    void doitFiltrerParMotifDAdmission(String motif, int attendus) throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Motif " + motif + "\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        admettre(unite, "2026-11-10T09:00", "M", 40);
        admettre(unite, "2026-11-10T10:00", "F", 91);

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?motif=" + motif);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(attendus));
    }

    @Test
    void doitExporterSeulementLesUsagersDuMotifDemande() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Export motif\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        admettre(unite, "2026-11-10T09:00", "F", 70);

        // Act
        MvcResult resultat = lire(pharmacienne, LISTES + "/" + liste + "/export?format=xlsx&motif=IC").andReturn();

        // Assert
        assertThat(resultat.getResponse().getStatus()).isEqualTo(200);
        assertThat(ligne(resultat.getResponse().getContentAsByteArray(), 1)).isNull();
    }

    @Test
    void doitRefuserUnMotifTropLongEnNommantLeParametre() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Motif trop long\",\"nature\":\"PERSONNELLE\"}");

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?motif=" + "M".repeat(21));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("motif"))
                .andExpect(jsonPath("$.erreurs[0].code").value("suivi.liste-travail.motif-trop-long"));
    }

    @Test
    void doitCombinerLesFiltresAValeursMultiplesDeLaListe() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Filtres combinés\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        admettre(unite, "2026-11-10T09:00", "M", 40);
        admettre(unite, "2026-11-10T10:00", "F", 91);

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?medecin=MD-1&medecin=MD-2&motif=IC&motif=PNEU"
                + "&specialite=MED");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void doitNeRetenirAucunUsagerQuandAucunNeRepondAuxFiltresCombines() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Filtres sans réponse\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        admettre(unite, "2026-11-10T09:00", "M", 40);

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?medecin=MD-2&specialite=MED");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitLireUneValeurAVirguleCommeDeuxValeursDuFiltre() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Valeurs à virgule\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        admettre(unite, "2026-11-10T09:00", "M", 40);

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?specialite=CARD,MED");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitRefuserUnCodeAvecUnSautDeLignePourSaFormeEtNonSaLongueur() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Code illisible\",\"nature\":\"PERSONNELLE\"}");

        // Act
        ResultActions reponse = mvc.perform(get(LISTES + "/" + liste + "/usagers").param("motif", "PN\nEU")
                .header(HttpHeaders.AUTHORIZATION, pharmacienne));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(1)))
                .andExpect(jsonPath("$.erreurs[0].champ").value("motif"))
                .andExpect(jsonPath("$.erreurs[0].code").value("suivi.liste-travail.filtre.code-invalide"));
    }

    @Test
    void doitRefuserTropDeValeursEtUnCodeTropLongEnNommantChaqueParametre() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Filtres refusés\",\"nature\":\"PERSONNELLE\"}");
        String medecins = IntStream.rangeClosed(1, 51).mapToObj(rang -> "medecin=MD-" + rang).collect(Collectors.joining("&"));

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?" + medecins + "&specialite=" + "S".repeat(21));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs", hasSize(2)))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'medecin')].code").value("suivi.liste-travail.filtre.trop-de-valeurs"))
                .andExpect(jsonPath("$.erreurs[?(@.champ == 'specialite')].code").value("suivi.liste-travail.filtre.code-trop-long"));
    }

    @Test
    void doitProposerLesValeursDesFiltresDeLaListeSeulementAuxGestionnairesDuTenant() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Valeurs des filtres\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        admettre(unite, "2026-11-10T09:00", "M", 40);
        admettre(unite, "2026-11-10T10:00", "F", 91);

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/valeurs-filtres");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.medecins", hasSize(1))).andExpect(jsonPath("$.medecins[0].code").value("MD-1"))
                .andExpect(jsonPath("$.medecins[0].nom").value("Dre Fictive"))
                .andExpect(jsonPath("$.motifs[0].code").value("PNEU")).andExpect(jsonPath("$.specialites[0].code").value("MED"));
    }

    @Test
    void doitReserverLesValeursDesFiltresALaPermissionDeGerer() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Valeurs réservées\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");

        // Act
        ResultActions reponse = lire(Jetons.porteur(locataire, "decision.alertes.lire"), LISTES + "/" + liste + "/valeurs-filtres");

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitTenirPourIntrouvableLaListeDUnAutreTenantALaLectureDesValeurs() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Valeurs étanches\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");

        // Act
        ResultActions reponse = lire(Jetons.porteur(UUID.randomUUID(), GERER), LISTES + "/" + liste + "/valeurs-filtres");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitTenirPourIntrouvableHorsDeLaPorteeDInstallationLaListeDUneUniteALaLectureDesValeurs() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Valeurs hors portée\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        admettre(unite, "2026-11-10T09:00", "M", 40);

        // Act
        ResultActions reponse = lire(Jetons.porteurLimite(locataire, autreInstallation, GERER), LISTES + "/" + liste + "/valeurs-filtres");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserUnOrdreInconnuEnNommantLeParametre() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Ordre inconnu\",\"nature\":\"PERSONNELLE\"}");

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?ordre=haut");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("ordre"));
    }

    @Test
    void doitRefuserUneAnnotationConcurrenteEnNommantSonAuteur() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Annotations\",\"nature\":\"PERSONNELLE\"}");
        UUID usager = admettre(unite, "2026-11-10T09:00", "F", 70);
        String entree = LISTES + "/" + liste + "/usagers/" + usager;
        ecrire(post(LISTES + "/" + liste + "/usagers"), null, "{\"patientId\":\"" + usager + "\"}").andExpect(status().isCreated());
        ecrire(put(entree), "\"0\"", "{\"annotation\":\"Réévaluer à 72 h\",\"estRetire\":false}")
                .andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions reponse = ecrire(put(entree), "\"0\"", "{\"annotation\":\"Autre\",\"estRetire\":false}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"))
                .andExpect(jsonPath("$.auteur").value("Utilisateur de test"));
    }

    @Test
    void doitExigerLaVersionLuePourModifierUneEntree() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Sans version\",\"nature\":\"PERSONNELLE\"}");

        // Act
        ResultActions reponse = ecrire(put(LISTES + "/" + liste + "/usagers/" + UUID.randomUUID()), null, "{\"estRetire\":true}");

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserDAjouterUnUsagerInconnuOuSansIdentifiant() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Inconnu\",\"nature\":\"PERSONNELLE\"}");

        // Act
        ResultActions reponse = ecrire(post(LISTES + "/" + liste + "/usagers"), null, "{\"patientId\":\"" + UUID.randomUUID() + "\"}");

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.patient-introuvable"));
        ecrire(post(LISTES + "/" + liste + "/usagers"), null, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("patientId"));
    }

    @Test
    void doitExporterLaListeEnExcelSansFormuleNiNom() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Export\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        UUID usager = admettre(unite, "2026-11-10T09:00", "F", 70);
        ecrire(post(LISTES + "/" + liste + "/usagers"), null, "{\"patientId\":\"" + usager + "\",\"annotation\":\"=1+1\"}")
                .andExpect(status().isCreated());

        // Act
        MvcResult resultat = lire(pharmacienne, LISTES + "/" + liste + "/export?format=xlsx").andReturn();

        // Assert
        assertThat(resultat.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultat.getResponse().getContentType()).contains("spreadsheetml");
        assertThat(resultat.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION)).contains("liste-de-travail-" + liste + ".xlsx");
        byte[] contenu = resultat.getResponse().getContentAsByteArray();
        assertThat(ligne(contenu, 0).getCell(0).getStringCellValue())
                .isIn("Usager (identifiant interne)", "Patient (internal identifier)");
        Row ligne = ligne(contenu, 1);
        assertThat(ligne.getCell(0).getStringCellValue()).isEqualTo(usager.toString());
        assertThat(ligne.getCell(16).getCellType()).isEqualTo(CellType.STRING);
        assertThat(ligne.getCell(16).getStringCellValue()).isEqualTo("=1+1");
        assertThat(ligne.getCell(11).getNumericCellValue()).isEqualTo(70);
    }

    private static Row ligne(byte[] classeur, int rang) throws java.io.IOException {
        try (XSSFWorkbook lu = new XSSFWorkbook(new ByteArrayInputStream(classeur))) {
            return lu.getSheetAt(0).getRow(rang);
        }
    }

    @Test
    void doitTaireLaListeDUneUniteHorsDeLaPortee() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Unité\",\"nature\":\"UNITE\",\"uniteId\":\"" + unite + "\"}");
        creer("{\"nom\":\"Personnelle\",\"nature\":\"PERSONNELLE\"}");
        String ailleurs = Jetons.porteurLimite(locataire, autreInstallation, GERER);

        // Act
        ResultActions reponse = lire(ailleurs, LISTES + "/" + liste);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.liste-travail-introuvable"));
        lire(ailleurs, LISTES).andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].nom", contains("Personnelle")));
        lire(ailleurs, LISTES + "/options").andExpect(status().isOk()).andExpect(jsonPath("$.unites").isEmpty());
    }

    @Test
    void doitRefuserDAjouterUnUsagerHorsDeLaPorteeDInstallationEtLeTaireDansLaListe() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Portée\",\"nature\":\"PERSONNELLE\"}");
        UUID usager = admettre(unite, "2026-11-10T09:00", "F", 70);
        ecrire(post(LISTES + "/" + liste + "/usagers"), null, "{\"patientId\":\"" + usager + "\"}").andExpect(status().isCreated());
        String ailleurs = Jetons.porteurLimite(locataire, autreInstallation, GERER);

        // Act
        ResultActions reponse = mvc.perform(post(LISTES + "/" + liste + "/usagers").header(HttpHeaders.AUTHORIZATION, ailleurs)
                .contentType(MediaType.APPLICATION_JSON).content("{\"patientId\":\"" + usager + "\"}"));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.patient-introuvable"));
        lire(ailleurs, LISTES + "/" + liste + "/usagers").andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitTenirPourIntrouvableLaListeDUnAutreTenant() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Étanche\",\"nature\":\"PERSONNELLE\"}");
        String autreTenant = Jetons.porteur(UUID.randomUUID(), GERER);

        // Act
        ResultActions reponse = lire(autreTenant, LISTES + "/" + liste + "/usagers");

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitReserverLesListesALaPermission() throws Exception {
        // Arrange
        String sansPermission = Jetons.porteur(locataire, "suivi.ligne-temps.lire");

        // Act
        ResultActions reponse = lire(sansPermission, LISTES);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("demandesInvalides")
    void doitRefuserUneDemandeDeCreationInvalideEnNommantLeChamp(String corps, String champ) throws Exception {
        // Act
        ResultActions reponse = ecrire(post(LISTES), null, corps);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(champ));
    }

    static Stream<Arguments> demandesInvalides() {
        return Stream.of(Arguments.of("{\"nom\":\"Nouvelle\",\"nature\":\"UNITE\",\"uniteId\":\"" + UUID.randomUUID() + "\"}",
                        "uniteId"),
                Arguments.of("{\"nom\":\"Nouvelle\",\"nature\":\"SPECIALITE\"}", "specialiteCode"),
                Arguments.of("{\"nom\":\"Nouvelle\",\"nature\":\"AUTRE\"}", "nature"),
                Arguments.of("{\"nature\":\"PERSONNELLE\"}", "nom"));
    }

    @Test
    void doitRefuserUneUniteInconnueAvecSonCodeStable() throws Exception {
        // Act
        ResultActions reponse = ecrire(post(LISTES), null, "{\"nom\":\"Nouvelle\",\"nature\":\"UNITE\",\"uniteId\":\""
                + UUID.randomUUID() + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("suivi.liste-travail.unite-inconnue"));
    }

    @Test
    void doitRefuserUnNomDejaPrisDansLeTenant() throws Exception {
        // Arrange
        creer("{\"nom\":\"Prise\",\"nature\":\"PERSONNELLE\"}");

        // Act
        ResultActions reponse = ecrire(post(LISTES), null, "{\"nom\":\"Prise\",\"nature\":\"PERSONNELLE\"}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("suivi.liste-travail.nom-deja-utilise"));
    }

    @Test
    void doitRenommerUneListeSurLaVersionLueEtRendreSaNouvelleEtiquette() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Cardio\",\"nature\":\"SPECIALITE\",\"specialiteCode\":\"CARD\"}");

        // Act
        ResultActions reponse = ecrire(put(LISTES + "/" + liste), "\"0\"", "{\"nom\":\"Cardiologie\"}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        lire(pharmacienne, LISTES + "/" + liste).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.nom").value("Cardiologie")).andExpect(jsonPath("$.specialiteCode").value("CARD"))
                .andExpect(jsonPath("$.nature").value("SPECIALITE"));
    }

    @Test
    void doitProposerLesUnitesAvecLeurInstallationEtLesSpecialitesEnCours() throws Exception {
        // Arrange
        admettre(unite, "2026-11-10T09:00", "F", 70);

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/options");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.unites[0].id").value(unite.toString()))
                .andExpect(jsonPath("$.unites[0].installationNom").value("Hôpital de Sept-Îles"))
                .andExpect(jsonPath("$.specialites[*].code", contains("MED")));
    }

    @Test
    void doitComposerUneListeDeSpecialite() throws Exception {
        // Arrange
        String liste = creer("{\"nom\":\"Médecine interne\",\"nature\":\"SPECIALITE\",\"specialiteCode\":\"MED\"}");
        UUID usager = admettre(UUID.randomUUID(), "2026-11-10T09:00", "F", 70);

        // Act
        ResultActions reponse = lire(pharmacienne, LISTES + "/" + liste + "/usagers?enAlerte=false&tri=DUREE");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].patientId", contains(usager.toString())))
                .andExpect(jsonPath("$.elements[0].sejour.dureeJours").value(greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.elements[0].origine").value("PORTEE"));
    }

    private String creer(String corps) throws Exception {
        MvcResult resultat = ecrire(post(LISTES), null, corps).andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\"")).andExpect(header().exists(HttpHeaders.LOCATION)).andReturn();
        return com.jayway.jsonpath.JsonPath.read(resultat.getResponse().getContentAsString(), "$.id");
    }

    private ResultActions lire(String jeton, String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions ecrire(MockHttpServletRequestBuilder requete, String version, String corps) throws Exception {
        MockHttpServletRequestBuilder complete = requete.header(HttpHeaders.AUTHORIZATION, pharmacienne)
                .contentType(MediaType.APPLICATION_JSON).content(corps);
        return mvc.perform(version == null ? complete : complete.header(HttpHeaders.IF_MATCH, version));
    }

    private void installation(UUID id, String nom) {
        proprietaire().sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du) VALUES (?, ?, ?, ?, ?)")
                .params(locataire, id, "I-" + id.toString().substring(0, 6), nom, LocalDate.parse("2020-01-01")).update();
    }

    private UUID admettre(UUID uniteDAdmission, String admission, String sexe, int age) {
        UUID patient = UUID.randomUUID();
        proprietaire().sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite) "
                + "VALUES (?, ?, 'Fictif', 'Usager', 'FICTIF', DATE '1950-01-01', 'PROVISOIRE')").params(locataire, patient).update();
        Sejour sejour = Sejour.admettre(new SejourId(UUID.randomUUID()), new LocataireId(locataire), new ContexteSejour(
                new ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef(patient), new InstallationRef(installation),
                new NumeroVisite("V-" + patient.toString().substring(0, 8))), new Mouvement(new UniteRef(uniteDAdmission),
                LocalDateTime.parse(admission), NatureMouvement.ADMISSION));
        sejour.completerContexte(new ContexteClinique(Optional.of(new ContexteClinique.Medecin(new CodeSource("ADT", "MD-1"),
                "Dre Fictive")), Optional.of(new CodeSource("ADT", "MED")), Optional.of(new CodeSource("ADT", "PNEU")), Optional.empty()));
        sejour.fixerProfil(new ProfilAdmission(Optional.of(new CodeSource("ADT", sexe)), Optional.of(age)));
        sejours.ajouter(sejour);
        return patient;
    }

    private void alerter(UUID patient, int rang) {
        RegleDepistage regle = DecisionFabrique.approuvee(new LocataireId(locataire), "R-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(java.util.Locale.ROOT),
                DecisionFabrique.dureeMax(7, DecisionFabrique.AUJOURDHUI));
        regles.ajouter(regle);
        alertes.ajouter(Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), new CleAlerte(new LocataireId(locataire),
                new PatientRef(patient), regle.id())), new Emission(1, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("P" + rang, rang),
                new Motif("decision.motif.duree-depassee", Map.of("molecule", "MERO")), DecisionFabrique.SUGGESTION),
                DecisionFabrique.AUJOURDHUI, Instant.now()));
    }
}
