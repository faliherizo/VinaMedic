package ca.vinaitsolution.vinamedic.suivi.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Classement;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Mesure;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireMemoire;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.PatientsConnus;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammesMemoire;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejourRepositoryMemoire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPublieeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ConsommationJourVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationsMemoire;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobiensMemoire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ConsulterLigneTempsRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ConsulterLigneTempsGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionAntibiotiques;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionResultats;
import ca.vinaitsolution.vinamedic.suivi.application.service.LibellesLigneTemps;
import ca.vinaitsolution.vinamedic.suivi.application.service.SourcesLigneTemps;
import ca.vinaitsolution.vinamedic.suivi.application.vue.LigneTempsVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.LigneTempsConsultee;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.LigneTempsTropVolumineuse;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.service.ContinuiteAdministrations;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.EcartTolere;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FuseauPlateforme;
import ca.vinaitsolution.vinamedic.suivi.doublure.CataloguesSuivi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

/** Composition de la ligne du temps avec les doublures des ports publiés (VM-08, CA-1 à CA-7). */
class ConsulterLigneTempsTest {

    private static final LocalDate DU = LocalDate.parse("2026-11-01");
    private static final LocalDate AU = LocalDate.parse("2026-11-14");
    private static final Acteur PHARMACIENNE = new Acteur("pharmacienne-atb");
    private static final Classement CULTURE = new Classement(true, Optional.empty());

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID patient = UUID.randomUUID();
    private final AntimicrobiensMemoire antimicrobiens = new AntimicrobiensMemoire();
    private final AdministrationsMemoire administrations = new AdministrationsMemoire(antimicrobiens);
    private final LaboratoireMemoire laboratoire = new LaboratoireMemoire();
    private final AntibiogrammesMemoire antibiogrammes = new AntibiogrammesMemoire();
    private final SejourRepositoryMemoire sejours = new SejourRepositoryMemoire();
    private final CataloguesSuivi catalogues = new CataloguesSuivi();
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private final AtomicInteger lecturesCliniques = new AtomicInteger();
    private final Set<String> inactifs = new HashSet<>();
    private Antimicrobien piperacilline;

    @BeforeEach
    void preparer() {
        piperacilline = AntimicrobienFabrique.antimicrobien(locataire, "PIP-TAZO");
        antimicrobiens.ajouter(piperacilline);
    }

    @Test
    void doitComposerLesQuatreFamillesAuJourPres() {
        // Arrange
        admettre("2026-10-30T09:00");
        administrer(piperacilline, "2026-11-02T08:00", "2026-11-03T08:00", "2026-11-04T08:00");
        UUID culture = cultiver();
        antibiogrammes.ajouter(AntibiogrammeFabrique.isolat(locataire, new AntibiogrammeFabrique.Culture(patient, culture), "1",
                Instant.parse("2026-11-05T15:00:00Z")));
        UUID crp = catalogues.valeur(CataloguesSuivi.ANALYSES, "CRP", "Protéine C réactive", 2);
        mesurer(LocalDateTime.parse("2026-11-06T07:00"), new Mesure(new ValeurRef(crp), new ValeurMesuree("<5"),
                Optional.of("mg/L")));

        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.du()).isEqualTo(DU);
        assertThat(vue.au()).isEqualTo(AU);
        assertThat(vue.sejours()).singleElement().satisfies(sejour -> {
            assertThat(sejour.jourAdmission()).isEqualTo(LocalDate.parse("2026-10-30"));
            assertThat(sejour.jourSortie()).isEmpty();
        });
        assertThat(vue.antibiotiques()).singleElement().satisfies(antibiotique -> {
            assertThat(antibiotique.antimicrobien().code()).contains("PIP-TAZO");
            assertThat(antibiotique.antimicrobien().abreviation()).contains("PIP-TAZO");
            assertThat(antibiotique.voie()).isEqualTo("IV");
            assertThat(antibiotique.debut()).isEqualTo(LocalDate.parse("2026-11-02"));
            assertThat(antibiotique.fin()).isEqualTo(LocalDate.parse("2026-11-04"));
            assertThat(antibiotique.jours()).extracting(LigneTempsVue.JourAdministreVue::nombre).containsExactly(1, 1, 1);
        });
        assertThat(vue.cultures()).singleElement().satisfies(lue -> {
            assertThat(lue.jourPrelevement()).isEqualTo(LocalDate.parse("2026-11-03"));
            assertThat(lue.specimen().libelles()).containsEntry("fr-CA", "Hémoculture");
            assertThat(lue.versions()).extracting(LigneTempsVue.VersionCultureVue::statut,
                    LigneTempsVue.VersionCultureVue::jourReception).containsExactly(
                    tuple("PRELIMINAIRE", LocalDate.parse("2026-11-03")), tuple("FINAL", LocalDate.parse("2026-11-05")));
            assertThat(lue.isolats()).singleElement().satisfies(isolat -> assertThat(isolat.sensibilites())
                    .extracting(ligne -> ligne.antimicrobien().code().orElseThrow(), LigneTempsVue.SensibiliteVue::interpretation)
                    .containsExactly(tuple("VANCO", "S")));
        });
        assertThat(vue.analyses()).singleElement().satisfies(analyse -> {
            assertThat(analyse.analyse().libelles()).containsEntry("fr-CA", "Protéine C réactive");
            assertThat(analyse.mesures()).extracting(LigneTempsVue.MesureVue::jour, LigneTempsVue.MesureVue::valeur)
                    .containsExactly(tuple(LocalDate.parse("2026-11-06"), "<5"));
        });
    }

    @Test
    void doitSeparerUnAntibiotiqueInterrompuPuisRepris() {
        // Arrange
        administrer(piperacilline, "2026-11-02T08:00", "2026-11-03T08:00", "2026-11-06T08:00", "2026-11-07T08:00");

        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.antibiotiques()).extracting(LigneTempsVue.AntibiotiqueVue::debut, LigneTempsVue.AntibiotiqueVue::fin)
                .containsExactly(tuple(LocalDate.parse("2026-11-02"), LocalDate.parse("2026-11-03")),
                        tuple(LocalDate.parse("2026-11-06"), LocalDate.parse("2026-11-07")));
    }

    @Test
    void doitMarquerUnAntibiotiqueQuiDebordeLaFenetre() {
        // Arrange
        administrer(piperacilline, "2026-10-31T08:00", "2026-11-01T08:00", "2026-11-14T08:00", "2026-11-15T08:00");

        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.antibiotiques()).extracting(LigneTempsVue.AntibiotiqueVue::debut, LigneTempsVue.AntibiotiqueVue::fin,
                        LigneTempsVue.AntibiotiqueVue::commenceAvant, LigneTempsVue.AntibiotiqueVue::continueApres)
                .containsExactly(tuple(DU, DU, true, false), tuple(AU, AU, false, true));
    }

    @Test
    void doitConsignerLaConsultationAvantDeLireLesDonneesCliniques() {
        // Arrange
        ConsulterLigneTempsGestionnaire gestionnaire = gestionnaire(evenement -> {
            throw new IllegalStateException("journal indisponible");
        });

        // Act
        Throwable erreur = catchThrowable(() -> gestionnaire.traiter(requete(Optional.of(DU), Optional.of(AU))));

        // Assert
        assertThat(erreur).isInstanceOf(IllegalStateException.class);
        assertThat(lecturesCliniques).hasValue(0);
    }

    @Test
    void doitPublierLaConsultationDeLActeurPourLUsagerEtLaFenetre() {
        // Act
        gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(publies).containsExactly(new LigneTempsConsultee(locataire, PHARMACIENNE, patient, DU, AU));
        assertThat(lecturesCliniques).hasValue(1);
    }

    @Test
    void doitTenirPourIntrouvableUnUsagerInconnuSansRienConsigner() {
        // Arrange
        ConsulterLigneTempsRequete inconnu = new ConsulterLigneTempsRequete(locataire, PHARMACIENNE, UUID.randomUUID(),
                Optional.empty(), Optional.empty());

        // Act
        Throwable erreur = catchThrowable(() -> gestionnaire().traiter(inconnu));

        // Assert
        assertThat(erreur).isInstanceOf(PatientInconnu.class);
        assertThat(publies).isEmpty();
    }

    @Test
    void doitRefuserUneFenetreInvalideAvantToutAutreControle() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> gestionnaire().traiter(requete(Optional.of(AU), Optional.of(DU))));
    }

    @Test
    void doitPrendreLesQuatorzeJoursFinissantAujourdhuiParDefaut() {
        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(vue.du()).isEqualTo(LocalDate.parse("2026-11-15"));
        assertThat(vue.au()).isEqualTo(LocalDate.parse("2026-11-28"));
    }

    @Test
    void doitLireToutesLesPagesDesAdministrations() {
        // Arrange
        List<ConsommationJourVue> lignes = IntStream.range(0, 150).mapToObj(rang -> new ConsommationJourVue(
                DU.plusDays(rang % 14), "ATB-" + rang, "IV", "G", BigDecimal.ONE, 1)).toList();

        // Act
        LigneTempsVue vue = gestionnaire(new AdministrationsFixes(lignes, lignes.size()), publies::add)
                .traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.antibiotiques()).hasSize(150);
        assertThat(vue.antibiotiques().getFirst().antimicrobien().libelles()).isEmpty();
    }

    @Test
    void doitRefuserUneLigneDuTempsTropVolumineuse() {
        // Arrange
        AdministrationsFixes trop = new AdministrationsFixes(List.of(), CompositionAntibiotiques.LIGNES_MAXIMALES + 1L);

        // Act & Assert
        assertThatExceptionOfType(LigneTempsTropVolumineuse.class).isThrownBy(() -> gestionnaire(trop, publies::add)
                .traiter(requete(Optional.of(DU), Optional.of(AU))));
    }

    @Test
    void doitOrdonnerLesAnalysesSelonLeCatalogueEtGarderUneAnalyseRetireeSansLibelle() {
        // Arrange
        UUID creatinine = catalogues.valeur(CataloguesSuivi.ANALYSES, "CREAT", "Créatinine", 3);
        UUID crp = catalogues.valeur(CataloguesSuivi.ANALYSES, "CRP", "Protéine C réactive", 2);
        UUID retiree = UUID.randomUUID();
        mesurer(LocalDateTime.parse("2026-11-06T07:00"), new Mesure(new ValeurRef(retiree), new ValeurMesuree("3"),
                        Optional.empty()), new Mesure(new ValeurRef(creatinine), new ValeurMesuree("88"), Optional.of("µmol/L")),
                new Mesure(new ValeurRef(crp), new ValeurMesuree("12"), Optional.of("mg/L")));

        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.analyses()).extracting(analyse -> analyse.analyse().id().orElseThrow()).containsExactly(crp, creatinine,
                retiree);
        assertThat(vue.analyses().getLast().analyse().libelles()).isEmpty();
        assertThat(vue.analyses().getLast().analyse().code()).isEmpty();
    }

    @Test
    void doitPresenterUneCultureSansLibellesQuandLeTenantNAPasDesigneSesCatalogues() {
        // Arrange
        catalogues.aucuneDesignation();
        cultiver();

        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.cultures()).singleElement().satisfies(culture -> {
            assertThat(culture.specimen().libelles()).isEmpty();
            assertThat(culture.versions().getLast().organismes()).singleElement()
                    .satisfies(organisme -> assertThat(organisme.libelles()).isEmpty());
            assertThat(culture.isolats()).isEmpty();
        });
    }

    @Test
    void doitRendreUneLigneDuTempsVidePourUnUsagerSansDonnees() {
        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.sejours()).isEmpty();
        assertThat(vue.antibiotiques()).isEmpty();
        assertThat(vue.cultures()).isEmpty();
        assertThat(vue.analyses()).isEmpty();
    }

    @Test
    void doitTaireLesFamillesDesModulesDesactives() {
        // Arrange
        admettre("2026-10-30T09:00");
        administrer(piperacilline, "2026-11-02T08:00");
        cultiver();
        inactifs.addAll(Set.of("parcours", "pharmacie", "laboratoire"));

        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.sejours()).isEmpty();
        assertThat(vue.antibiotiques()).isEmpty();
        assertThat(vue.cultures()).isEmpty();
        assertThat(vue.analyses()).isEmpty();
    }

    @Test
    void doitTaireLesIsolatsQuandLaMicrobiologieEstDesactivee() {
        // Arrange
        UUID culture = cultiver();
        antibiogrammes.ajouter(AntibiogrammeFabrique.isolat(locataire, new AntibiogrammeFabrique.Culture(patient, culture), "1",
                Instant.parse("2026-11-05T15:00:00Z")));
        inactifs.add("microbiologie");

        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(DU), Optional.of(AU)));

        // Assert
        assertThat(vue.cultures()).singleElement().satisfies(lue -> assertThat(lue.isolats()).isEmpty());
    }

    @Test
    void doitMontrerUneCulturePreleveeAvantLaFenetreDontLaFinaleArriveDansLaFenetre() {
        // Arrange
        cultiver();

        // Act
        LigneTempsVue vue = gestionnaire().traiter(requete(Optional.of(LocalDate.parse("2026-11-05")), Optional.of(AU)));

        // Assert
        assertThat(vue.cultures()).singleElement().satisfies(lue -> {
            assertThat(lue.jourPrelevement()).isEqualTo(LocalDate.parse("2026-11-03"));
            assertThat(lue.versions().getLast().jourReception()).isEqualTo(LocalDate.parse("2026-11-05"));
        });
    }

    private ConsulterLigneTempsRequete requete(Optional<LocalDate> du, Optional<LocalDate> au) {
        return new ConsulterLigneTempsRequete(locataire, PHARMACIENNE, patient, du, au);
    }

    private ConsulterLigneTempsGestionnaire gestionnaire() {
        return gestionnaire(administrations, publies::add);
    }

    private ConsulterLigneTempsGestionnaire gestionnaire(PublicateurEvenements publicateur) {
        return gestionnaire(administrations, publicateur);
    }

    private ConsulterLigneTempsGestionnaire gestionnaire(AdministrationsPatient sourceAdministrations,
                                                         PublicateurEvenements publicateur) {
        LibellesLigneTemps libelles = new LibellesLigneTemps(catalogues, catalogues, catalogues, antimicrobiens);
        CompositionResultats resultats = new CompositionResultats(new ResultatsComptes(), antibiogrammes, libelles,
                new FuseauPlateforme(ZoneId.of("America/Toronto")));
        CompositionAntibiotiques antibiotiques = new CompositionAntibiotiques(sourceAdministrations,
                new ContinuiteAdministrations(new EcartTolere(1)), libelles);
        return new ConsulterLigneTempsGestionnaire(new ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers(
                new PatientsConnus(Set.of(patient.toString())), permission -> java.util.Optional.empty(),
                new ca.vinaitsolution.vinamedic.parcours.doublure.SejoursEnCoursMemoire(sejours),
                (tenant, sujet) -> ca.vinaitsolution.vinamedic.commun.application.vue.PermissionsEffectivesVue.aucune()),
                new SourcesLigneTemps(sejours, antibiotiques, resultats, tenant -> Set.copyOf(inactifs)), horloge(), publicateur);
    }

    private void admettre(String admission) {
        sejours.ajouter(Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(
                new ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef(patient), new InstallationRef(UUID.randomUUID()),
                new NumeroVisite("V-1")), new Mouvement(new UniteRef(UUID.randomUUID()), LocalDateTime.parse(admission),
                NatureMouvement.ADMISSION)));
    }

    private void administrer(Antimicrobien antimicrobien, String... moments) {
        Arrays.stream(moments).forEach(moment -> administrations.ajouter(AdministrationFabrique.ajout(
                AdministrationFabrique.faits(new ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef(patient),
                        antimicrobien, LocalDateTime.parse(moment)), locataire, "ADM-" + moment)));
    }

    /** Hémoculture préliminaire (reçue le 3 au soir à Toronto, le 4 en UTC) puis finale le 5 ; rend l'identifiant du résultat. */
    private UUID cultiver() {
        UUID hemoculture = catalogues.valeur(CataloguesSuivi.SPECIMENS, "HEMOC", "Hémoculture", 1);
        UUID organisme = catalogues.valeur(CataloguesSuivi.ORGANISMES, "SAUR", "Staphylococcus aureus", 1);
        ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef usager =
                new ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef(patient);
        Resultat culture = Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire, new Resultat.Rattachement(usager,
                new OrigineResultat("SIL-P", "L-1")), new VersionResultat(StatutResultat.PRELIMINAIRE, Optional.empty(),
                new VersionResultat.Constats(new ValeurRef(hemoculture), LocalDateTime.parse("2026-11-03T08:00"), List.of(),
                        List.of(), CULTURE), Instant.parse("2026-11-04T03:30:00Z")));
        culture.reviser(usager, new VersionResultat(StatutResultat.FINAL, Optional.empty(), new VersionResultat.Constats(
                new ValeurRef(hemoculture), LocalDateTime.parse("2026-11-03T08:00"), List.of(new ValeurRef(organisme)), List.of(),
                CULTURE),
                Instant.parse("2026-11-05T15:00:00Z")));
        laboratoire.ajouter(culture);
        return culture.id().valeur();
    }

    private void mesurer(LocalDateTime prelevement, Mesure... mesures) {
        laboratoire.ajouter(Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire, new Resultat.Rattachement(
                new ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef(patient),
                new OrigineResultat("SIL-P", "B-" + UUID.randomUUID())), new VersionResultat(StatutResultat.FINAL,
                Optional.empty(), new VersionResultat.Constats(new ValeurRef(UUID.randomUUID()), prelevement, List.of(),
                List.of(mesures)), Instant.parse("2026-11-06T15:00:00Z"))));
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.parse("2026-11-28T15:00:00Z");
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.parse("2026-11-28");
            }
        };
    }

    /** Le laboratoire en mémoire, dont chaque lecture clinique est comptée (consignation préalable, CA-5). */
    private final class ResultatsComptes implements ResultatsPatient {

        @Override
        public List<CulturePublieeVue> cultures(LocataireId tenant,
                String patientId, PeriodeResultatsVue periode, int limite) {
            lecturesCliniques.incrementAndGet();
            return laboratoire.cultures(tenant, patientId, periode, limite);
        }

        @Override
        public List<MesurePublieeVue> mesures(LocataireId tenant,
                String patientId, PeriodeResultatsVue periode, int limite) {
            return laboratoire.mesures(tenant, patientId, periode, limite);
        }
    }

    /** Agrégat par jour fixe, paginé comme le port : {@code total} annoncé, éléments de la page demandée. */
    private record AdministrationsFixes(List<ConsommationJourVue> lignes, long total) implements AdministrationsPatient {

        @Override
        public Page<AdministrationPublieeVue> enVigueur(LocataireId tenant, String patientId, PeriodeAdministrationsVue periode,
                                                        Pagination pagination) {
            return new Page<>(List.of(), pagination.page(), pagination.taille(), 0);
        }

        @Override
        public Page<ConsommationJourVue> parJour(LocataireId tenant, String patientId, PeriodeAdministrationsVue periode,
                                                 Pagination pagination) {
            return new Page<>(lignes.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                    pagination.taille(), total);
        }
    }
}
