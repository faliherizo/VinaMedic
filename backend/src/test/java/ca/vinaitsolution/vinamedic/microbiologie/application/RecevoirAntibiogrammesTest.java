package ca.vinaitsolution.vinamedic.microbiologie.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatHistoriqueVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.RecevoirAntibiogrammesCommande;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.RecevoirAntibiogrammesGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.mappeur.TraductionAntibiogrammeMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.evenement.AntibiogrammeRecu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.AntimicrobienInconnu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.InterpretationIllisible;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.ParametresIncomplets;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.ResultatIntrouvable;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammesMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.VoisinsMicrobiologie;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Réception et lecture des antibiogrammes contre les doublures (VM-05, CA-1 à CA-5, CA-7, CA-9). */
class RecevoirAntibiogrammesTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-02T18:00:00Z");
    private static final LocalDateTime PRELEVEMENT = LocalDateTime.parse("2026-11-02T07:00");
    private static final String INSTALLATION = "0f000000-0000-4000-8000-0000000000c1";
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID patient = UUID.randomUUID();
    private final UUID resultat = UUID.randomUUID();
    private final UUID specimen = UUID.randomUUID();
    private final UUID antibiogrammeCree = UUID.randomUUID();
    private final AntibiogrammesMemoire memoire = new AntibiogrammesMemoire();
    private final VoisinsMicrobiologie voisins = new VoisinsMicrobiologie();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final RecevoirAntibiogrammesGestionnaire reception = new RecevoirAntibiogrammesGestionnaire(memoire,
            new TraductionAntibiogrammeMappeur(voisins, voisins, voisins, voisins),
            new RecevoirAntibiogrammesGestionnaire.Laboratoire(voisins, voisins),
            new RecevoirAntibiogrammesGestionnaire.Services(() -> antibiogrammeCree, new HorlogeReglable(MAINTENANT), publies::add,
                    voisins));
    private UUID sarm;

    @BeforeEach
    void configurer() {
        UUID organismes = voisins.catalogueOrganismes();
        sarm = voisins.valeur(organismes, "SARM", "MRSA");
        UUID antibiotiques = voisins.catalogueAntibiotiques();
        voisins.valeur(antibiotiques, "PIP-TAZO", "PTZ");
        voisins.valeur(antibiotiques, "VANCO", "VAN");
        voisins.valeur(antibiotiques, "RETIRE", "OLD");
        voisins.antimicrobien("PIP-TAZO", "PTZ-L");
        voisins.antimicrobien("VANCO", "VAN-L");
        voisins.resultat("L-1", new ResultatHistoriqueVue(resultat, patient, Optional.empty(), specimen, List.of(sarm), PRELEVEMENT));
        voisins.patient(patient);
    }

    @Test
    void doitCreerLAntibiogrammeDeLIsolatEtLePublier() {
        // Act
        reception.traiter(commande("PRELIMINAIRE", organisme(), ligne("PTZ", "S"), ligne("VAN", "R")));

        // Assert
        assertThat(publies).containsExactly(new AntibiogrammeRecu(locataire, antibiogrammeCree, resultat, patient,
                Optional.empty(), sarm, "PRELIMINAIRE", 1, PRELEVEMENT, List.of(new AntibiogrammeRecu.Sensibilite("PIP-TAZO", "S"),
                new AntibiogrammeRecu.Sensibilite("VANCO", "R"))));
        assertThat(lire().elements()).singleElement().satisfies(vue -> {
            assertThat(vue.numeroIsolat()).isEqualTo("1");
            assertThat(vue.versions()).singleElement().satisfies(version -> {
                assertThat(version.typeSpecimen()).isEqualTo(specimen);
                assertThat(version.recuLe()).isEqualTo(MAINTENANT);
                assertThat(version.sensibilites()).containsExactly(new AntibiogrammeVue.SensibiliteVue("PIP-TAZO", "S",
                        Optional.of("<=0.5"), Optional.of("mg/L"), Optional.of("MIC")), new AntibiogrammeVue.SensibiliteVue(
                        "VANCO", "R", Optional.of("<=0.5"), Optional.of("mg/L"), Optional.of("MIC")));
            });
        });
    }

    @Test
    void doitAjouterLaVersionFinaleALaPreliminaire() {
        // Arrange
        reception.traiter(commande("PRELIMINAIRE", organisme(), ligne("PTZ", "S")));

        // Act
        reception.traiter(commande("FINAL", organisme(), ligne("PTZ", "R")));

        // Assert
        assertThat(lire().elements().getFirst().versions()).extracting(AntibiogrammeVue.VersionVue::statut)
                .containsExactly("PRELIMINAIRE", "FINAL");
        assertThat(publies).hasSize(2);
    }

    @Test
    void doitIgnorerUnRenvoiAuContenuInchange() {
        // Arrange
        reception.traiter(commande("FINAL", organisme(), ligne("PTZ", "S")));

        // Act
        reception.traiter(commande("FINAL", organisme(), ligne("PTZ", "S")));

        // Assert
        assertThat(lire().elements().getFirst().versions()).hasSize(1);
        assertThat(publies).hasSize(1);
    }

    @Test
    void doitNeRienFaireSansSensibilite() {
        // Act
        reception.traiter(commande("FINAL", organisme(), new AntibiogrammesRecusVue.Observation("564-5", "1", "100000", "UFC/mL",
                "", "")));

        // Assert
        assertThat(memoire.identifiants()).isEmpty();
        assertThat(publies).isEmpty();
    }

    @Test
    void doitRefuserUnAntibiotiqueSansCorrespondance() {
        // Arrange
        RecevoirAntibiogrammesCommande commande = commande("FINAL", organisme(), ligne("XYZ", "S"));

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceAbsente.class).isThrownBy(() -> reception.traiter(commande))
                .extracting(ExceptionMetier::code).isEqualTo(CorrespondanceAbsente.ANTIBIOTIQUE);
    }

    @Test
    void doitRefuserUneCorrespondanceQuiNeDesigneAucunAntimicrobien() {
        // Arrange
        RecevoirAntibiogrammesCommande commande = commande("FINAL", organisme(), ligne("OLD", "S"));

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienInconnu.class).isThrownBy(() -> reception.traiter(commande));
    }

    @Test
    void doitRefuserUnOrganismeSansCorrespondance() {
        // Arrange
        RecevoirAntibiogrammesCommande commande = commande("FINAL", new AntibiogrammesRecusVue.Observation("11475-1", "1", "ZZZ",
                "", "", ""), ligne("PTZ", "S"));

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceAbsente.class).isThrownBy(() -> reception.traiter(commande))
                .extracting(ExceptionMetier::code).isEqualTo(CorrespondanceAbsente.ORGANISME);
    }

    @Test
    void doitRefuserUneInterpretationIllisible() {
        // Arrange
        RecevoirAntibiogrammesCommande commande = commande("FINAL", organisme(), ligne("PTZ", "SDD"));

        // Act & Assert
        assertThatExceptionOfType(InterpretationIllisible.class).isThrownBy(() -> reception.traiter(commande));
    }

    @Test
    void doitRefuserUnResultatQueLeLaboratoireNAPasRecu() {
        // Arrange
        RecevoirAntibiogrammesCommande commande = new RecevoirAntibiogrammesCommande(locataire, new AntibiogrammesRecusVue("SIL-P",
                "L-404", "FINAL", INSTALLATION, List.of(organisme(), ligne("PTZ", "S"))));

        // Act & Assert
        assertThatExceptionOfType(ResultatIntrouvable.class).isThrownBy(() -> reception.traiter(commande));
    }

    @Test
    void doitExigerLeCatalogueDesAntibiotiques() {
        // Arrange
        VoisinsMicrobiologie sansDesignation = new VoisinsMicrobiologie();
        sansDesignation.catalogueOrganismes();
        RecevoirAntibiogrammesGestionnaire incomplete = new RecevoirAntibiogrammesGestionnaire(memoire,
                new TraductionAntibiogrammeMappeur(sansDesignation, sansDesignation, sansDesignation, sansDesignation),
                new RecevoirAntibiogrammesGestionnaire.Laboratoire(sansDesignation, sansDesignation),
                new RecevoirAntibiogrammesGestionnaire.Services(UUID::randomUUID, new HorlogeReglable(MAINTENANT), publies::add,
                        sansDesignation));
        RecevoirAntibiogrammesCommande commande = commande("FINAL", organisme(), ligne("PTZ", "S"));

        // Act & Assert
        assertThatExceptionOfType(ParametresIncomplets.class).isThrownBy(() -> incomplete.traiter(commande));
    }

    @Test
    void doitExigerLeCatalogueDesOrganismes() {
        // Arrange
        TraductionAntibiogrammeMappeur traduction = new TraductionAntibiogrammeMappeur(new VoisinsMicrobiologie(),
                voisins, voisins, new VoisinsMicrobiologie());

        // Act & Assert
        assertThatExceptionOfType(ParametresIncomplets.class).isThrownBy(() -> traduction.preparer(locataire, "SIL-P"));
    }

    @Test
    void doitIgnorerLesAntibiogrammesDUnTenantDontLeModuleEstDesactive() {
        // Arrange
        voisins.desactiver("microbiologie");

        // Act
        reception.traiter(commande("FINAL", organisme(), ligne("XYZ", "SDD")));

        // Assert
        assertThat(memoire.identifiants()).isEmpty();
        assertThat(publies).isEmpty();
    }

    @Test
    void doitRefuserUnStatutInconnuParUnCodeStable() {
        // Arrange
        RecevoirAntibiogrammesCommande commande = commande("ANNULE", organisme(), ligne("PTZ", "S"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> reception.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("statut", StatutAntibiogramme.INVALIDE));
    }

    @Test
    void doitRefuserUneInstallationMalFormeeParUnCodeStable() {
        // Arrange
        RecevoirAntibiogrammesCommande commande = new RecevoirAntibiogrammesCommande(locataire, new AntibiogrammesRecusVue("SIL-P",
                "L-1", "FINAL", "pas-un-uuid", List.of(organisme(), ligne("PTZ", "S"))));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> reception.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("installationId", InstallationRef.INVALIDE));
    }

    private Page<AntibiogrammeVue> lire() {
        return memoire.duPatient(locataire, new PatientRef(patient), new Pagination(1, 20));
    }

    private RecevoirAntibiogrammesCommande commande(String statut, AntibiogrammesRecusVue.Observation... observations) {
        return new RecevoirAntibiogrammesCommande(locataire, new AntibiogrammesRecusVue("SIL-P", "L-1", statut, INSTALLATION,
                List.of(observations)));
    }

    private static AntibiogrammesRecusVue.Observation organisme() {
        return new AntibiogrammesRecusVue.Observation("11475-1", "1", "MRSA", "", "", "");
    }

    private static AntibiogrammesRecusVue.Observation ligne(String antibiotique, String interpretation) {
        return new AntibiogrammesRecusVue.Observation(antibiotique, "1", "<=0.5", "mg/L", interpretation, "MIC");
    }
}
