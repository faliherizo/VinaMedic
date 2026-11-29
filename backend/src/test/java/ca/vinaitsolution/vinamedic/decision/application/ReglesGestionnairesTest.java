package ca.vinaitsolution.vinamedic.decision.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.ApprouverVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.CreerRegleCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.RedigerVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.RefuserVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ApprouverVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.CreerRegleGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.RedigerVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.RefuserVersionGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerPrioritesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerReglesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireRegleRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerPrioritesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerReglesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerStrategiesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireRegleGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.validator.ContenuRegleValidator;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.StrategieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.VersionRedigeeVue;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.PrioritesNonDesignees;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ReglesTropNombreuses;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.StatutVersion;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.APPROBATEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.brouillon;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Gestionnaires des règles (EF-23) : création, rédaction, quatre yeux, refus, validation nommant chaque champ, lectures. */
class ReglesGestionnairesTest {

    private static final Map<String, String> SUGGESTION = Map.of("fr-CA", "Réévaluer", "en-CA", "Reassess");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ReglesMemoire regles = new ReglesMemoire();
    private final VoisinsDecision voisins = new VoisinsDecision().nom("redacteur", "Pharm. Rédacteur");
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final PolitiquesDepistage politiques = PolitiquesDepistage.livrees();
    private final ContenuRegleValidator validateur = new ContenuRegleValidator(politiques, voisins, voisins);
    private final CreerRegleGestionnaire creation = new CreerRegleGestionnaire(regles, validateur, UUID::randomUUID, horloge);
    private final RedigerVersionGestionnaire redaction = new RedigerVersionGestionnaire(regles, validateur, horloge);
    private final ApprouverVersionGestionnaire approbation = new ApprouverVersionGestionnaire(regles, horloge);
    private final RefuserVersionGestionnaire refus = new RefuserVersionGestionnaire(regles, horloge);

    private static RedigerVersionCommande.Contenu contenu(String strategie, Map<String, String> parametres) {
        return new RedigerVersionCommande.Contenu(strategie, parametres, "URGENTE", AUJOURDHUI, SUGGESTION, 7, null);
    }

    private RegleId creer() {
        return creation.traiter(new CreerRegleCommande(locataire, "DUREE-CARBA", Map.of("fr-CA", "Durée"),
                contenu("DUREE_DEPASSEE", Map.of("dureeMaxJours", "7", "molecules", "MERO")), REDACTEUR));
    }

    @Test
    void doitCreerUneRegleEtSonPremierBrouillonActif() {
        // Act
        RegleId id = creer();

        // Assert
        assertThat(regles.parId(locataire, id)).hasValueSatisfying(regle -> {
            assertThat(regle.versions()).singleElement().satisfies(version -> {
                assertThat(version.statut()).isEqualTo(StatutVersion.BROUILLON);
                assertThat(version.contenu().estActive()).isTrue();
                assertThat(version.contenu().parametres().valeurs()).containsEntry("molecules", "MERO");
            });
            assertThat(regle.revision().auteur()).contains(REDACTEUR);
        });
    }

    @Test
    void doitRapporterToutesLesErreursDeSaisieEnUneFois() {
        // Arrange
        CreerRegleCommande saisie = new CreerRegleCommande(locataire, "x", Map.of(), new RedigerVersionCommande.Contenu("INCONNUE",
                Map.of(), "?", null, Map.of(), null, false), REDACTEUR);

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(saisie)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("code", "libelles", "strategie",
                        "priorite", "suggestion", "effetDu", "delaiRearmementJours"));
    }

    @Test
    void doitNommerLeParametreInvalideLaMoleculeInconnueEtLaPrioriteHorsEchelle() {
        // Arrange
        Map<String, String> parametres = new HashMap<>(Map.of("dureeMaxJours", "120", "molecules", "MERO,INCONNUE"));
        CreerRegleCommande saisie = new CreerRegleCommande(locataire, "DUREE", Map.of("fr-CA", "Durée"),
                new RedigerVersionCommande.Contenu("DUREE_DEPASSEE", parametres, "ABSENTE", AUJOURDHUI, SUGGESTION, 400, true),
                REDACTEUR);

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(saisie)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("parametres.dureeMaxJours", "decision.parametre.hors-bornes"),
                        new ErreurChamp("priorite", ContenuRegleValidator.PRIORITE_INCONNUE),
                        new ErreurChamp("delaiRearmementJours", "decision.regle.delai-invalide")));
    }

    @Test
    void doitNommerUneMoleculeAbsenteDuReferentiel() {
        // Arrange
        CreerRegleCommande saisie = new CreerRegleCommande(locataire, "DESESCALADE", Map.of("fr-CA", "Désescalade"),
                contenu("DESESCALADE_POSSIBLE", Map.of("alternatives", "CEFTRI,INCONNUE", "fenetreJours", "7")), REDACTEUR);

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(saisie)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("parametres.alternatives",
                        ContenuRegleValidator.MOLECULE_INCONNUE)));
    }

    @Test
    void doitExigerQueLEchelleDePrioriteSoitDesignee() {
        // Arrange
        voisins.sansEchelle();

        // Act & Assert
        assertThatThrownBy(this::creer).isInstanceOf(PrioritesNonDesignees.class);
    }

    @Test
    void doitRefuserUneRegleDeTropQuandLaBorneEstAtteinte() {
        // Arrange
        IntStream.range(0, RegleRepository.REGLES_MAXIMUM).forEach(rang -> regles.ajouter(brouillon(locataire, "R" + rang,
                dureeMax(7, AUJOURDHUI))));

        // Act & Assert
        assertThatThrownBy(this::creer).isInstanceOf(ReglesTropNombreuses.class);
    }

    @Test
    void doitRedigerApprouverPuisRefuserSurLaVersionLue() {
        // Arrange
        RegleId id = creer();
        approbation.traiter(new ApprouverVersionCommande(locataire, id, 1, VersionAgregat.INITIALE, APPROBATEUR));
        VersionRedigeeVue redigee = redaction.traiter(new RedigerVersionCommande(locataire, id,
                contenu("DUREE_DEPASSEE", Map.of("dureeMaxJours", "5")), new VersionAgregat(1), REDACTEUR));

        // Act
        VersionAgregat apresRefus = refus.traiter(new RefuserVersionCommande(locataire, id, redigee.numero(), "Seuil trop bas",
                new VersionAgregat(redigee.version()), APPROBATEUR));

        // Assert
        assertThat(redigee).isEqualTo(new VersionRedigeeVue(2, 2));
        assertThat(apresRefus).isEqualTo(new VersionAgregat(3));
        assertThat(regles.parId(locataire, id).orElseThrow().versions()).extracting(version -> version.statut())
                .containsExactly(StatutVersion.APPROUVEE, StatutVersion.REFUSEE);
    }

    @Test
    void doitTenirPourIntrouvableLaRegleDUnAutreTenantDansChaqueCommande() {
        // Arrange
        RegleId id = creer();
        LocataireId voisin = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> approbation.traiter(new ApprouverVersionCommande(voisin, id, 1, VersionAgregat.INITIALE,
                APPROBATEUR))).isInstanceOf(RegleIntrouvable.class);
    }

    @Test
    void doitRefuserDeRefuserOuRedigerPourUneRegleInconnue() {
        // Arrange
        RegleId inconnue = new RegleId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> refus.traiter(new RefuserVersionCommande(locataire, inconnue, 1, "non", VersionAgregat.INITIALE,
                APPROBATEUR))).isInstanceOf(RegleIntrouvable.class);
    }

    @Test
    void doitRefuserDeRedigerPourUneRegleInconnue() {
        // Arrange
        RegleId inconnue = new RegleId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> redaction.traiter(new RedigerVersionCommande(locataire, inconnue,
                contenu("DUREE_DEPASSEE", Map.of("dureeMaxJours", "5")), VersionAgregat.INITIALE, REDACTEUR)))
                .isInstanceOf(RegleIntrouvable.class);
    }

    @Test
    void doitListerLesReglesAvecLesNomsDesAuteursEtLaVersionEnVigueur() {
        // Arrange
        RegleId id = creer();
        approbation.traiter(new ApprouverVersionCommande(locataire, id, 1, VersionAgregat.INITIALE, APPROBATEUR));
        ListerReglesGestionnaire liste = new ListerReglesGestionnaire(regles.lecture(), voisins, horloge);

        // Act
        Page<RegleVue> page = liste.traiter(new ListerReglesRequete(locataire, new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(regle -> assertThat(regle.versions()).singleElement()
                .satisfies(version -> {
                    assertThat(version.redigePar()).contains("Pharm. Rédacteur");
                    assertThat(version.decidePar()).isEmpty();
                    assertThat(version.estEnVigueur()).isTrue();
                }));
    }

    @Test
    void doitLireUneRegleSansVersionEnVigueurTantQueLeBrouillonNEstPasApprouve() {
        // Arrange
        RegleId id = creer();
        LireRegleGestionnaire lecture = new LireRegleGestionnaire(regles.lecture(), voisins, horloge);

        // Act
        Optional<RegleVue> regle = lecture.traiter(new LireRegleRequete(locataire, id));

        // Assert
        assertThat(regle).hasValueSatisfying(lue -> assertThat(lue.versions()).singleElement()
                .satisfies(version -> assertThat(version.estEnVigueur()).isFalse()));
        assertThat(lecture.traiter(new LireRegleRequete(new LocataireId(UUID.randomUUID()), id))).isEmpty();
    }

    @Test
    void doitLivrerLesStrategiesEtLEchelleDePriorite() {
        // Act
        List<StrategieVue> strategies = new ListerStrategiesGestionnaire(politiques).traiter();

        // Assert
        assertThat(strategies).hasSize(8).first().satisfies(strategie -> {
            assertThat(strategie.code()).isEqualTo("DUREE_DEPASSEE");
            assertThat(strategie.parametres()).extracting(StrategieVue.ParametreVue::nom)
                    .containsExactly("molecules", "classesAtc", "dureeMaxJours");
        });
        assertThat(new ListerPrioritesGestionnaire(voisins).traiter(new ListerPrioritesRequete(locataire)))
                .extracting(priorite -> priorite.code()).containsExactly("URGENTE", "FAIBLE");
    }
}
