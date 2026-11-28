package ca.vinaitsolution.vinamedic.suivi.api;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Classement;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Mesure;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ligne du temps de l'usager contre PostgreSQL réel (VM-08, CA-1 à CA-6) : composition des quatre familles au jour près depuis les
 * modules propriétaires, consultation consignée, tenant étanche, permission, fenêtre validée.
 */
class LigneTempsControllerTest extends IntegrationPostgres {

    private static final String FENETRE = "?du=2026-11-01&au=2026-11-14";
    private static final Classement CULTURE = new Classement(true, Optional.empty());

    private final UUID locataire = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final String pharmacienne = Jetons.porteur(locataire, "suivi.ligne-temps.lire");

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    @Autowired
    private AdministrationRepository administrations;

    @Autowired
    private ResultatRepository resultats;

    @Autowired
    private AntibiogrammeRepository antibiogrammes;

    @Autowired
    private SejourRepository sejours;

    private Antimicrobien piperacilline;

    @BeforeEach
    void inscrireLUsager() {
        proprietaire().sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite) "
                + "VALUES (?, ?, 'Côté', 'Ève', 'COTE', DATE '1940-01-01', 'PROVISOIRE')").params(locataire, patient).update();
        piperacilline = AntimicrobienFabrique.antimicrobien(new LocataireId(locataire), "PIP-TAZO");
        antimicrobiens.ajouter(piperacilline);
    }

    @Test
    void doitComposerLesQuatreFamillesAuJourPres() throws Exception {
        // Arrange
        activerLaMicrobiologie();
        admettre();
        administrer("2026-11-02T08:00", "2026-11-03T08:00", "2026-11-04T08:00");
        UUID culture = cultiver();
        antibiogrammes.ajouter(AntibiogrammeFabrique.isolat(new LocataireId(locataire),
                new AntibiogrammeFabrique.Culture(patient, culture), "1", Instant.parse("2026-11-05T15:00:00Z")));
        UUID crp = suivreLaCrp();
        mesurer(new Mesure(new ValeurRef(crp), new ValeurMesuree("<5"), Optional.of("mg/L")));

        // Act
        ResultActions reponse = consulter(pharmacienne, patient, FENETRE);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.du").value("2026-11-01")).andExpect(jsonPath("$.au").value("2026-11-14"))
                .andExpect(jsonPath("$.sejours[0].jourAdmission").value("2026-10-30"))
                .andExpect(jsonPath("$.sejours[0].jourSortie").doesNotExist())
                .andExpect(jsonPath("$.antibiotiques", hasSize(1)))
                .andExpect(jsonPath("$.antibiotiques[0].antimicrobien.code").value("PIP-TAZO"))
                .andExpect(jsonPath("$.antibiotiques[0].voie").value("IV"))
                .andExpect(jsonPath("$.antibiotiques[0].debut").value("2026-11-02"))
                .andExpect(jsonPath("$.antibiotiques[0].fin").value("2026-11-04"))
                .andExpect(jsonPath("$.antibiotiques[0].jours[*].jour", contains("2026-11-02", "2026-11-03", "2026-11-04")))
                .andExpect(jsonPath("$.cultures[0].resultatId").value(culture.toString()))
                .andExpect(jsonPath("$.cultures[0].jourPrelevement").value("2026-11-03"))
                .andExpect(jsonPath("$.cultures[0].versions[*].statut", contains("PRELIMINAIRE", "FINAL")))
                .andExpect(jsonPath("$.cultures[0].versions[*].jourReception", contains("2026-11-03", "2026-11-05")))
                .andExpect(jsonPath("$.cultures[0].isolats[0].sensibilites[0].antimicrobien.code").value("VANCO"))
                .andExpect(jsonPath("$.cultures[0].isolats[0].sensibilites[0].interpretation").value("S"))
                .andExpect(jsonPath("$.analyses[0].analyse.libelles['fr-CA']").value("Protéine C réactive"))
                .andExpect(jsonPath("$.analyses[0].mesures[0].jour").value("2026-11-06"))
                .andExpect(jsonPath("$.analyses[0].mesures[0].valeur").value("<5"))
                .andExpect(jsonPath("$.analyses[0].mesures[0].unite").value("mg/L"));
    }

    @Test
    void doitSeparerUnAntibiotiqueInterrompuPuisRepris() throws Exception {
        // Arrange
        administrer("2026-11-02T08:00", "2026-11-03T08:00", "2026-11-06T08:00", "2026-11-07T08:00");

        // Act
        ResultActions reponse = consulter(pharmacienne, patient, FENETRE);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.antibiotiques[*].debut", contains("2026-11-02", "2026-11-06")))
                .andExpect(jsonPath("$.antibiotiques[*].fin", contains("2026-11-03", "2026-11-07")));
    }

    @Test
    void doitConsignerLaConsultationDeLaLigneDuTemps() throws Exception {
        // Act
        consulter(pharmacienne, patient, FENETRE).andExpect(status().isOk());

        // Assert
        assertThat(proprietaire().sql("SELECT nature, element_id FROM audit.consultation_sensible WHERE locataire_id = ? "
                + "AND patient_id = ?").params(locataire, patient).query((ligne, rang) -> ligne.getString("nature") + "/"
                + ligne.getObject("element_id")).list()).containsExactly("LIGNE_TEMPS/" + patient);
    }

    @Test
    void doitTenirPourIntrouvableLUsagerDUnAutreTenantSansRienConsigner() throws Exception {
        // Arrange
        UUID autreLocataire = UUID.randomUUID();
        String voisin = Jetons.porteur(autreLocataire, "suivi.ligne-temps.lire");

        // Act
        ResultActions reponse = consulter(voisin, patient, FENETRE);

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("suivi.patient-introuvable"));
        assertThat(proprietaire().sql("SELECT count(*) FROM audit.consultation_sensible WHERE patient_id = ?").param(patient)
                .query(Long.class).single()).isZero();
    }

    @Test
    void doitReserverLaLigneDuTempsALaPermission() throws Exception {
        // Act
        ResultActions reponse = consulter(Jetons.porteur(locataire, "patient.lire", "microbiologie.lire"), patient, FENETRE);

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "du={0}, au={1}")
    @CsvSource({"2026-11-14,2026-11-01", "2026-01-01,2026-04-03"})
    void doitRefuserUneFenetreInverseeOuDePlusDe92Jours(String du, String au) throws Exception {
        // Act
        ResultActions reponse = consulter(pharmacienne, patient, "?du=" + du + "&au=" + au);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("au"))
                .andExpect(jsonPath("$.erreurs[0].code").value("suivi.ligne-temps.periode-invalide"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"du,2026-13-01", "au,hier"})
    void doitNommerLeParametreMalForme(String parametre, String valeur) throws Exception {
        // Act
        ResultActions reponse = consulter(pharmacienne, patient, "?" + parametre + "=" + valeur);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value(parametre));
    }

    /** La microbiologie est inactive par défaut (ADR 0043) : ses isolats ne sont lus qu'une fois activée pour le tenant. */
    private void activerLaMicrobiologie() throws Exception {
        mvc.perform(post("/api/v1/plateforme/locataires/" + locataire + "/modules").header(HttpHeaders.AUTHORIZATION,
                Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"inactifs\": []}")).andExpect(status().isNoContent());
    }

    private ResultActions consulter(String jeton, UUID usager, String fenetre) throws Exception {
        return mvc.perform(get("/api/v1/patients/" + usager + "/ligne-temps" + fenetre).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private void admettre() {
        sejours.ajouter(Sejour.admettre(new SejourId(UUID.randomUUID()), new LocataireId(locataire), new ContexteSejour(
                new ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef(patient), new InstallationRef(UUID.randomUUID()),
                new NumeroVisite("V-" + patient.toString().substring(0, 8))), new Mouvement(new UniteRef(UUID.randomUUID()),
                LocalDateTime.parse("2026-10-30T09:00"), NatureMouvement.ADMISSION)));
    }

    private void administrer(String... moments) {
        List.of(moments).forEach(moment -> administrations.ajouter(AdministrationFabrique.ajout(AdministrationFabrique.faits(
                new ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef(patient), piperacilline,
                LocalDateTime.parse(moment)), new LocataireId(locataire), "ADM-" + moment)));
    }

    /** Hémoculture préliminaire reçue le 3 au soir à Toronto (le 4 en UTC), finale le 5. */
    private UUID cultiver() {
        ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef usager =
                new ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef(patient);
        ValeurRef hemoculture = new ValeurRef(UUID.randomUUID());
        Resultat culture = Resultat.recevoir(new ResultatId(UUID.randomUUID()), new LocataireId(locataire),
                new Resultat.Rattachement(usager, new OrigineResultat("SIL-P", "L-" + patient)), new VersionResultat(
                        StatutResultat.PRELIMINAIRE, Optional.empty(), new VersionResultat.Constats(hemoculture,
                        LocalDateTime.parse("2026-11-03T08:00"), List.of(), List.of(), CULTURE), Instant.parse("2026-11-04T03:30:00Z")));
        resultats.ajouter(culture);
        culture.reviser(usager, new VersionResultat(StatutResultat.FINAL, Optional.empty(), new VersionResultat.Constats(
                hemoculture, LocalDateTime.parse("2026-11-03T08:00"), List.of(new ValeurRef(UUID.randomUUID())), List.of(), CULTURE),
                Instant.parse("2026-11-05T15:00:00Z")));
        resultats.mettreAJour(culture);
        return culture.id().valeur();
    }

    private void mesurer(Mesure mesure) {
        resultats.ajouter(Resultat.recevoir(new ResultatId(UUID.randomUUID()), new LocataireId(locataire), new Resultat.Rattachement(
                new ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef(patient),
                new OrigineResultat("SIL-P", "B-" + patient)), new VersionResultat(StatutResultat.FINAL, Optional.empty(),
                new VersionResultat.Constats(new ValeurRef(UUID.randomUUID()), LocalDateTime.parse("2026-11-06T07:00"), List.of(),
                        List.of(mesure)), Instant.parse("2026-11-06T15:00:00Z"))));
    }

    /** Le tenant désigne son catalogue des analyses suivies, qui nomme la CRP ; rend la valeur. */
    private UUID suivreLaCrp() {
        UUID catalogue = UUID.randomUUID();
        UUID crp = UUID.randomUUID();
        proprietaire().sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (?, ?, 'analyse-suivie', "
                + "'{\"fr-CA\": \"Analyses suivies\"}'::jsonb)").params(locataire, catalogue).update();
        proprietaire().sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) "
                + "VALUES (?, ?, ?, 'CRP', '{\"fr-CA\": \"Protéine C réactive\", \"en-CA\": \"C-reactive protein\"}'::jsonb, 1, "
                + "DATE '2020-01-01')").params(locataire, crp, catalogue).update();
        proprietaire().sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) "
                + "VALUES (?, 'laboratoire.analyses-suivies', ?)").params(locataire, catalogue).update();
        return crp;
    }
}
