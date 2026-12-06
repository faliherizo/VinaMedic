package ca.vinaitsolution.vinamedic.intervention.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.VersionRequise;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.identite.doublure.AnnuaireAuteursMemoire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ConsignerInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CorrigerInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SuivreInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.ConsignerInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.CorrigerInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.SuivreInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireInterventionRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerCataloguesInterventionRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.ListerInterventionsRequete;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.LireInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerCataloguesInterventionGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire.ListerInterventionsGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.service.Ecritures;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.service.LieuxDesUsagers;
import ca.vinaitsolution.vinamedic.intervention.application.service.UnitesAutorisees;
import ca.vinaitsolution.vinamedic.intervention.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.intervention.application.validator.SaisieInterventionValidator;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionLocaliseeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.LieuUsagerVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.InterventionJournalisee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.CataloguesNonDesignes;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionsMemoire;
import ca.vinaitsolution.vinamedic.intervention.doublure.VoisinsIntervention;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.doublure.ParcoursFabrique;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejourRepositoryMemoire;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejoursEnCoursMemoire;
import ca.vinaitsolution.vinamedic.suivi.doublure.StructureMemoire;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.MEDECIN;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.PHARMACIENNE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

/** Cas d'utilisation du module intervention sur doublures (CA-1 à CA-3, CA-6, CA-7). */
class InterventionGestionnairesTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-06-15");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID patient = UUID.randomUUID();
    private final InterventionsMemoire interventions = new InterventionsMemoire();
    private final VoisinsIntervention.Catalogues catalogues = new VoisinsIntervention.Catalogues();
    private final VoisinsIntervention.Patients patients = new VoisinsIntervention.Patients();
    private final VoisinsIntervention.Alertes alertes = new VoisinsIntervention.Alertes();
    private final VoisinsIntervention.Publications publications = new VoisinsIntervention.Publications();
    private final VoisinsIntervention.Unite unite = new VoisinsIntervention.Unite();
    private final AnnuaireAuteursMemoire annuaire = new AnnuaireAuteursMemoire();
    private final SaisieInterventionValidator validateur = new SaisieInterventionValidator(catalogues, patients);
    private final Ecritures ecritures = new Ecritures(interventions, publications, new HorlogeReglable(MAINTENANT), unite);
    private final ConsignerInterventionGestionnaire consignation = new ConsignerInterventionGestionnaire(validateur, ecritures, alertes,
            UUID::randomUUID);
    private final SuivreInterventionGestionnaire suivi = new SuivreInterventionGestionnaire(validateur, ecritures);
    private final CorrigerInterventionGestionnaire correction = new CorrigerInterventionGestionnaire(validateur, ecritures);
    private final Habillage habillage = new Habillage(catalogues, annuaire);

    InterventionGestionnairesTest() {
        patients.inscrire(patient.toString());
        catalogues.designer(locataire);
    }

    private ConsignerInterventionCommande consigner(Optional<UUID> alerte, Optional<VersionAgregat> version) {
        return new ConsignerInterventionCommande(locataire, new ConsignerInterventionCommande.Demande(patient, alerte, "DESESCALADE",
                "Passer à la ceftriaxone", Optional.empty()), version, PHARMACIENNE);
    }

    private InterventionId consignee() {
        return consignation.traiter(consigner(Optional.empty(), Optional.empty()));
    }

    private SuivreInterventionCommande suivre(InterventionId id, VersionAgregat version, Optional<String> resultat) {
        return new SuivreInterventionCommande(locataire, id, new SuivreInterventionCommande.Demande(AUJOURDHUI, "Prescripteur joint",
                resultat), version, MEDECIN);
    }

    @Test
    void doitConsignerUneInterventionEtLaJournaliser() {
        // Act
        InterventionId id = consignation.traiter(consigner(Optional.empty(), Optional.empty()));

        // Assert
        Intervention intervention = interventions.parId(locataire, id).orElseThrow();
        assertThat(intervention.type().code()).isEqualTo("DESESCALADE");
        assertThat(intervention.du()).isEqualTo(AUJOURDHUI);
        assertThat(publications.evenements()).singleElement().isEqualTo(new InterventionJournalisee(locataire, PHARMACIENNE,
                id.valeur(), patient, "CONSIGNATION"));
        assertThat(alertes.traitees()).isEmpty();
        assertThat(unite.executions()).isEqualTo(1);
    }

    @Test
    void doitTraiterLAlerteSurSaVersionLueDansLaMemeUnite() {
        // Arrange
        UUID alerte = UUID.randomUUID();

        // Act
        consignation.traiter(consigner(Optional.of(alerte), Optional.of(new VersionAgregat(2))));

        // Assert
        assertThat(alertes.traitees()).containsExactly(alerte + "|" + patient + "|2|pharmacienne");
        assertThat(unite.executions()).isEqualTo(1);
    }

    @Test
    void doitExigerLaVersionDeLAlerte() {
        // Act & Assert
        assertThatThrownBy(() -> consignation.traiter(consigner(Optional.of(UUID.randomUUID()), Optional.empty())))
                .isInstanceOf(VersionRequise.class);
    }

    @Test
    void doitNeRienEcrireQuandLAlerteEstRefusee() {
        // Arrange
        alertes.refuser(new ModificationConcurrente(Optional.of("medecin"), MAINTENANT));
        ConsignerInterventionCommande commande = consigner(Optional.of(UUID.randomUUID()), Optional.of(VersionAgregat.INITIALE));

        // Act
        Throwable refus = catchThrowable(() -> consignation.traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(interventions.lecture().lister(locataire, CriteresInterventions.AUCUN, new Pagination(1, 20)).total()).isZero();
        assertThat(publications.evenements()).isEmpty();
    }

    @Test
    void doitRapporterToutesLesErreursDeSaisieEnUneFois() {
        // Arrange
        ConsignerInterventionCommande commande = new ConsignerInterventionCommande(locataire, new ConsignerInterventionCommande.Demande(
                UUID.randomUUID(), Optional.empty(), "ANCIEN", " ", Optional.of("INCONNU")), Optional.empty(), PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> consignation.traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs())
                .satisfies(erreurs -> assertThat(erreurs).extracting("champ", "code").containsExactly(
                        tuple("patientId", "intervention.patient.inconnu"), tuple("type", "intervention.type.inconnu"),
                        tuple("recommandation", "intervention.recommandation.invalide"),
                        tuple("resultat", "intervention.resultat.inconnu")));
    }

    @Test
    void doitRefuserUnUsagerAbsent() {
        // Arrange
        ConsignerInterventionCommande commande = new ConsignerInterventionCommande(locataire, new ConsignerInterventionCommande.Demande(
                null, Optional.empty(), "ARRET", "Cesser", Optional.of("ACCEPTEE")), Optional.empty(), PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> consignation.traiter(commande)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitExigerLesCataloguesDesignes() {
        // Arrange
        catalogues.retirerDesignation(locataire);

        // Act & Assert
        assertThatThrownBy(() -> consignation.traiter(consigner(Optional.empty(), Optional.empty())))
                .isInstanceOf(CataloguesNonDesignes.class);
    }

    @Test
    void doitSuivreSurLaVersionLueEtRendreLaNouvelle() {
        // Arrange
        InterventionId id = consignee();

        // Act
        VersionAgregat nouvelle = suivi.traiter(suivre(id, VersionAgregat.INITIALE, Optional.of("ACCEPTEE")));

        // Assert
        assertThat(nouvelle).isEqualTo(new VersionAgregat(1));
        assertThat(interventions.parId(locataire, id).orElseThrow().resultat()).map(code -> code.code()).contains("ACCEPTEE");
        assertThat(publications.evenements()).extracting(evenement -> ((InterventionJournalisee) evenement).nature())
                .containsExactly("CONSIGNATION", "SUIVI");
    }

    @Test
    void doitRefuserLeSuiviDUneInterventionIntrouvable() {
        // Act & Assert
        assertThatThrownBy(() -> suivi.traiter(suivre(new InterventionId(UUID.randomUUID()), VersionAgregat.INITIALE,
                Optional.empty()))).isInstanceOf(InterventionIntrouvable.class);
    }

    @Test
    void doitRefuserUnSuiviSansDateNiCommentaire() {
        // Arrange
        InterventionId id = consignee();
        SuivreInterventionCommande commande = new SuivreInterventionCommande(locataire, id, new SuivreInterventionCommande.Demande(
                null, "", Optional.of("ACCEPTEE")), VersionAgregat.INITIALE, MEDECIN);

        // Act & Assert
        assertThatThrownBy(() -> suivi.traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs()).asList().hasSize(2);
    }

    @Test
    void doitRefuserUnSuiviSurUneVersionDepassee() {
        // Arrange
        InterventionId id = consignee();
        suivi.traiter(suivre(id, VersionAgregat.INITIALE, Optional.empty()));

        // Act & Assert
        assertThatThrownBy(() -> suivi.traiter(suivre(id, VersionAgregat.INITIALE, Optional.empty())))
                .isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitCorrigerParUneEntreeMotivee() {
        // Arrange
        InterventionId id = consignee();
        CorrigerInterventionCommande commande = new CorrigerInterventionCommande(locataire, id, new CorrigerInterventionCommande.Demande(
                "Type mal choisi", Optional.of("ARRET"), Optional.empty(), Optional.of("Cesser l'antibiotique")),
                VersionAgregat.INITIALE, PHARMACIENNE);

        // Act
        VersionAgregat nouvelle = correction.traiter(commande);

        // Assert
        Intervention corrigee = interventions.parId(locataire, id).orElseThrow();
        assertThat(nouvelle).isEqualTo(new VersionAgregat(1));
        assertThat(corrigee.type().code()).isEqualTo("ARRET");
        assertThat(corrigee.historique().getLast().motif()).isPresent();
    }

    @Test
    void doitRefuserUneCorrectionSansMotifOuDUneInterventionIntrouvable() {
        // Arrange
        CorrigerInterventionCommande commande = new CorrigerInterventionCommande(locataire, new InterventionId(UUID.randomUUID()),
                new CorrigerInterventionCommande.Demande("", Optional.empty(), Optional.of("REFUSEE"), Optional.empty()),
                VersionAgregat.INITIALE, PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> correction.traiter(commande)).isInstanceOf(InterventionIntrouvable.class);
    }

    @Test
    void doitRefuserUneCorrectionSansMotif() {
        // Arrange
        InterventionId id = consignee();
        CorrigerInterventionCommande commande = new CorrigerInterventionCommande(locataire, id, new CorrigerInterventionCommande.Demande(
                null, Optional.of("ANCIEN"), Optional.empty(), Optional.of(" ")), VersionAgregat.INITIALE, PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> correction.traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs()).asList().hasSize(3);
    }

    @Test
    void doitHabillerLaListeDesLibellesEtDuNomDeLAuteur() {
        // Arrange
        consignee();
        annuaire.inscrire(locataire, "pharmacienne", "Léa Roy");
        ListerInterventionsGestionnaire liste = liste(new StructureMemoire(locataire), new SejourRepositoryMemoire());

        // Act
        Page<InterventionLocaliseeVue> page = liste.traiter(new ListerInterventionsRequete(locataire, CriteresInterventions.AUCUN,
                new Pagination(1, 20)));

        // Assert
        InterventionLocaliseeVue localisee = page.elements().getFirst();
        InterventionResumeVue resume = localisee.intervention();
        assertThat(resume.etat().type().libelles()).containsEntry("fr-CA", "Désescalade");
        assertThat(resume.consignation().par().nomAffiche()).contains("Léa Roy");
        assertThat(resume.etat().resultat()).isEmpty();
        assertThat(localisee.lieu()).isEmpty();
    }

    @Test
    void doitLocaliserChaqueInterventionDeLaPageParLeSejourDeSonUsager() {
        // Arrange
        consignee();
        StructureMemoire structure = new StructureMemoire(locataire);
        UniteVue medecine = structure.unite("Hôpital de Hull", "Médecine");
        SejourRepositoryMemoire sejours = new SejourRepositoryMemoire();
        sejours.ajouter(ParcoursFabrique.enCours(locataire, patient, medecine.installationId(), medecine.id()));
        ListerInterventionsGestionnaire liste = liste(structure, sejours);

        // Act
        Page<InterventionLocaliseeVue> page = liste.traiter(new ListerInterventionsRequete(locataire, CriteresInterventions.AUCUN,
                new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).singleElement().extracting(InterventionLocaliseeVue::lieu).isEqualTo(Optional.of(new LieuUsagerVue(
                medecine.installationId(), "Hôp", Optional.of(new LieuUsagerVue.Unite(medecine.id(), "Médecine")))));
    }

    /** Liste sur ces doublures de structure et de séjours, permission de lecture sur tout le tenant. */
    private ListerInterventionsGestionnaire liste(StructureMemoire structure, SejourRepositoryMemoire sejours) {
        SejoursEnCoursMemoire enCours = new SejoursEnCoursMemoire(sejours);
        UnitesAutorisees autorisees = new UnitesAutorisees(structure, permission -> Optional.empty(), "intervention.lire");
        return new ListerInterventionsGestionnaire(interventions.lecture(), new UsagersDesUnites(enCours, ignore -> Set.of(), autorisees),
                habillage, new LieuxDesUsagers(enCours, ignore -> Set.of(), autorisees));
    }

    @Test
    void doitHabillerLHistoriqueEtTairLeSujetSansCompte() {
        // Arrange
        InterventionId id = consignee();
        suivi.traiter(suivre(id, VersionAgregat.INITIALE, Optional.of("REFUSEE")));
        LireInterventionGestionnaire lecture = new LireInterventionGestionnaire(interventions.lecture(), habillage);

        // Act
        InterventionVue vue = lecture.traiter(new LireInterventionRequete(locataire, id)).orElseThrow();

        // Assert
        assertThat(vue.historique()).extracting(entree -> entree.par().nomAffiche()).containsExactly(Optional.empty(), Optional.empty());
        assertThat(vue.historique().getLast().resultat()).map(valeur -> valeur.libelles().get("fr-CA")).contains("Refusée");
        assertThat(vue.resume().etat().resultat()).map(valeur -> valeur.code()).contains("REFUSEE");
    }

    @Test
    void doitGarderLeCodeSeulDUneValeurQuiNeFigurePlusAuCatalogue() {
        // Arrange
        InterventionId id = consignee();
        catalogues.retirerDesignation(locataire);
        LireInterventionGestionnaire lecture = new LireInterventionGestionnaire(interventions.lecture(), habillage);

        // Act
        InterventionVue vue = lecture.traiter(new LireInterventionRequete(locataire, id)).orElseThrow();

        // Assert
        assertThat(vue.resume().etat().type().libelles()).isEmpty();
        assertThat(vue.resume().etat().type().estEnVigueur()).isFalse();
    }

    @Test
    void doitListerLesCataloguesDuTenant() {
        // Arrange
        ListerCataloguesInterventionGestionnaire gestionnaire = new ListerCataloguesInterventionGestionnaire(catalogues);

        // Act
        var vue = gestionnaire.traiter(new ListerCataloguesInterventionRequete(locataire));

        // Assert
        assertThat(vue.types()).extracting(valeur -> valeur.code()).containsExactly("DESESCALADE", "ARRET", "ANCIEN");
        assertThat(vue.resultats()).hasSize(2);
    }
}
