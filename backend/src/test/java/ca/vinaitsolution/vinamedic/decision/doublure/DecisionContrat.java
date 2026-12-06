package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.port.AlertesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.CodeRegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.SituationCle;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.CodeRegleDejaUtilise;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.FiltresAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PrioriteAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.StatutVersion;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.APPROBATEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.brouillon;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Contrat des ports du module decision, exécuté contre les doublures et contre Spring Data JPA / SQL sur PostgreSQL réel (LSP) :
 * règles en ajout seul sous verrou optimiste, alerte ouverte unique par clé, historique compté, liste triée par rang de
 * priorité, port publié borné au tenant.
 */
public interface DecisionContrat {

    RegleRepository regles();

    RegleLecture lectureRegles();

    AlerteRepository alertes();

    AlerteLecture lectureAlertes();

    AlertesUsagers alertesUsagers();

    /** Exécute dans une transaction (le verrou de la clé l'exige pour l'adaptateur réel). */
    <T> T enTransaction(Supplier<T> traitement);

    private RegleDepistage regleEnregistree(LocataireId locataire, String code) {
        RegleDepistage regle = brouillon(locataire, code, dureeMax(7, AUJOURDHUI));
        regles().ajouter(regle);
        return regles().parId(locataire, regle.id()).orElseThrow();
    }

    private Alerte alerteEnregistree(LocataireId locataire, PatientRef patient, RegleDepistage regle, int rang) {
        Alerte alerte = Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), new CleAlerte(locataire, patient,
                regle.id())), new Emission(1, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("P" + rang, rang),
                new Motif("decision.motif.duree-depassee", Map.of("molecule", "MERO", "jours", "9")), SUGGESTION), AUJOURDHUI,
                MAINTENANT.plusSeconds(rang));
        alertes().ajouter(alerte);
        return alertes().parId(locataire, alerte.id()).orElseThrow();
    }

    @Test
    default void doitRelireUneRegleEtSesVersionsDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RegleDepistage regle = regleEnregistree(locataire, "DUREE");

        // Act
        List<RegleDepistage> toutes = regles().toutes(locataire);

        // Assert
        assertThat(toutes).singleElement().satisfies(relue -> {
            assertThat(relue.versions()).singleElement().satisfies(version -> {
                assertThat(version.contenu()).isEqualTo(dureeMax(7, AUJOURDHUI));
                assertThat(version.redaction().par()).isEqualTo(REDACTEUR);
            });
            assertThat(relue.libelles()).isEqualTo(regle.libelles());
        });
        assertThat(regles().nombre(locataire)).isEqualTo(1);
        assertThat(regles().parId(new LocataireId(UUID.randomUUID()), regle.id())).isEmpty();
        assertThat(regles().toutes(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDeRegleDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        regleEnregistree(locataire, "DUREE");

        // Act & Assert
        assertThatThrownBy(() -> regles().ajouter(brouillon(locataire, "DUREE", dureeMax(5, AUJOURDHUI))))
                .isInstanceOf(CodeRegleDejaUtilise.class);
    }

    @Test
    default void doitEnregistrerLaDecisionPuisUnNouveauBrouillonSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RegleDepistage regle = regleEnregistree(locataire, "DUREE");
        VersionRegle approuvee = regle.approuver(1, AUJOURDHUI, modification(regle, APPROBATEUR));
        regles().deciderVersion(regle, VersionAgregat.INITIALE, approuvee);
        RegleDepistage relue = regles().parId(locataire, regle.id()).orElseThrow();
        VersionRegle brouillon = relue.rediger(dureeMax(3, AUJOURDHUI), AUJOURDHUI, modification(relue, REDACTEUR));

        // Act
        regles().ajouterVersion(relue, new VersionAgregat(1), brouillon);

        // Assert
        RegleDepistage finale = regles().parId(locataire, regle.id()).orElseThrow();
        assertThat(finale.versions()).extracting(VersionRegle::statut).containsExactly(StatutVersion.APPROUVEE, StatutVersion.BROUILLON);
        assertThat(finale.version(1).decision()).hasValueSatisfying(signature -> assertThat(signature.par()).isEqualTo(APPROBATEUR));
        assertThat(finale.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(finale.revision().auteur()).contains(REDACTEUR);
    }

    @Test
    default void doitRefuserUneEcritureDeRegleSurUneVersionDepasseeEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RegleDepistage lueParLUn = regleEnregistree(locataire, "DUREE");
        RegleDepistage lueParLAutre = regles().parId(locataire, lueParLUn.id()).orElseThrow();
        regles().deciderVersion(lueParLUn, VersionAgregat.INITIALE, lueParLUn.refuser(1, "non", modification(lueParLUn,
                APPROBATEUR)));
        VersionRegle approuvee = lueParLAutre.approuver(1, AUJOURDHUI, modification(lueParLAutre, APPROBATEUR));

        // Act & Assert
        assertThatThrownBy(() -> regles().deciderVersion(lueParLAutre, VersionAgregat.INITIALE, approuvee))
                .isInstanceOfSatisfying(ModificationConcurrente.class, conflit -> assertThat(conflit.sujetAuteur())
                        .contains(APPROBATEUR.sujet()));
    }

    @Test
    default void doitListerLesReglesParCodeAvecLeursVersions() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        regleEnregistree(locataire, "ZETA");
        regleEnregistree(locataire, "ALPHA");

        // Act
        Page<RegleVue> page = lectureRegles().lister(locataire, new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).singleElement().satisfies(regle -> {
            assertThat(regle.code()).isEqualTo("ALPHA");
            assertThat(regle.versions()).singleElement().satisfies(version -> {
                assertThat(version.parametres()).containsEntry("dureeMaxJours", "7");
                assertThat(version.redigePar()).contains(REDACTEUR.sujet());
                assertThat(version.statut()).isEqualTo("BROUILLON");
            });
        });
        assertThat(lectureRegles().parId(new LocataireId(UUID.randomUUID()), new RegleId(page.elements().getFirst().id())))
                .isEmpty();
        assertThat(lectureRegles().lister(new LocataireId(UUID.randomUUID()), new Pagination(1, 20)).elements()).isEmpty();
    }

    @Test
    default void doitVerrouillerLaCleEtRendreLAlerteOuvertePuisLaDerniereCloture() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        RegleDepistage regle = regleEnregistree(locataire, "DUREE");
        Alerte ouverte = alerteEnregistree(locataire, patient, regle, 1);

        // Act
        SituationCle situation = enTransaction(() -> alertes().verrouiller(locataire, patient, regle.id()));

        // Assert
        assertThat(situation.ouverte()).hasValueSatisfying(alerte -> {
            assertThat(alerte.id()).isEqualTo(ouverte.id());
            assertThat(alerte.emission()).isEqualTo(ouverte.emission());
            assertThat(alerte.suivi()).isEqualTo(ouverte.suivi());
            assertThat(alerte.transitionsEnregistrees()).isEqualTo(1);
        });
        assertThat(situation.derniereCloture()).isEmpty();
    }

    @Test
    default void doitEnregistrerUnChangementDEtatEtLAjouterALHistorique() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        RegleDepistage regle = regleEnregistree(locataire, "DUREE");
        Alerte alerte = alerteEnregistree(locataire, patient, regle, 1);
        alerte.declarerImpertinente("non pertinente", AUJOURDHUI, modification(alerte, REDACTEUR));

        // Act
        alertes().enregistrer(alerte);

        // Assert
        Alerte relue = alertes().parId(locataire, alerte.id()).orElseThrow();
        assertThat(relue.suivi().etat()).isEqualTo(EtatAlerte.IMPERTINENTE);
        assertThat(relue.revision().auteur()).contains(REDACTEUR);
        assertThat(relue.transitionsEnregistrees()).isEqualTo(2);
        assertThat(enTransaction(() -> alertes().verrouiller(locataire, patient, regle.id())))
                .isEqualTo(new SituationCle(Optional.empty(), Optional.of(AUJOURDHUI)));
    }

    @Test
    default void doitRefuserUnChangementDEtatSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RegleDepistage regle = regleEnregistree(locataire, "DUREE");
        Alerte alerte = alerteEnregistree(locataire, new PatientRef(UUID.randomUUID()), regle, 1);
        Alerte concurrente = alertes().parId(locataire, alerte.id()).orElseThrow();
        alerte.marquerVue(modification(alerte, APPROBATEUR));
        alertes().enregistrer(alerte);
        concurrente.reporter(AUJOURDHUI.plusDays(1), AUJOURDHUI, modification(concurrente, REDACTEUR));

        // Act & Assert
        assertThatThrownBy(() -> alertes().enregistrer(concurrente)).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit.sujetAuteur()).contains(APPROBATEUR.sujet()));
    }

    @Test
    default void doitListerParRangDePrioriteEtFiltrerParEtatPrioriteNouveauteEtUsager() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        RegleDepistage regle = regleEnregistree(locataire, "DUREE");
        RegleDepistage autre = regleEnregistree(locataire, "AUTRE");
        Alerte faible = alerteEnregistree(locataire, patient, regle, 3);
        Alerte urgente = alerteEnregistree(locataire, new PatientRef(UUID.randomUUID()), autre, 1);
        urgente.marquerVue(modification(urgente, REDACTEUR));
        alertes().enregistrer(urgente);

        // Act
        Page<AlerteVue> toutes = lectureAlertes().lister(locataire, CriteresAlertes.deLUsager(Optional.empty(), AUJOURDHUI,
                new Pagination(1, 20)));

        // Assert
        assertThat(toutes.elements()).extracting(AlerteVue::id).containsExactly(urgente.id().valeur(), faible.id().valeur());
        assertThat(toutes.elements().getLast()).satisfies(vue -> {
            assertThat(vue.estNouvelleDuJour()).isTrue();
            assertThat(vue.regle().code()).isEqualTo("DUREE");
            assertThat(vue.motifArguments()).containsEntry("jours", "9");
            assertThat(vue.suggestion()).isEqualTo(SUGGESTION.parLangue());
            assertThat(vue.reporteeAu()).isEmpty();
        });
        assertThat(lectureAlertes().lister(locataire, new CriteresAlertes(new FiltresAlertes(Set.of(EtatAlerte.VUE), Set.of("P1"),
                Set.of(), Set.of()), true, Optional.of(patient), Optional.empty(), AUJOURDHUI, new Pagination(1, 20))).total()).isZero();
        assertThat(lectureAlertes().lister(locataire, new CriteresAlertes(new FiltresAlertes(Set.of(), Set.of("P3"), Set.of(),
                Set.of()), true, Optional.of(patient), Optional.empty(), AUJOURDHUI, new Pagination(1, 20))).elements()).hasSize(1);
        assertThat(lectureAlertes().parId(locataire, urgente.id(), AUJOURDHUI)).map(AlerteVue::version).contains(1L);
        assertThat(lectureAlertes().parId(new LocataireId(UUID.randomUUID()), urgente.id(), AUJOURDHUI)).isEmpty();
    }

    @Test
    default void doitCombinerLesFiltresAValeursMultiplesEtLesUsagersDesUnites() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef premier = new PatientRef(UUID.randomUUID());
        PatientRef second = new PatientRef(UUID.randomUUID());
        RegleDepistage duree = regleEnregistree(locataire, "DUREE");
        RegleDepistage dose = regleEnregistree(locataire, "DOSE");
        Alerte urgente = alerteEnregistree(locataire, premier, duree, 1);
        Alerte moyenne = alerteEnregistree(locataire, second, dose, 2);
        alerteEnregistree(locataire, second, regleEnregistree(locataire, "AUTRE"), 3);
        FiltresAlertes filtres = new FiltresAlertes(Set.of(EtatAlerte.NOUVELLE, EtatAlerte.VUE), Set.of("P1", "P2"),
                Set.of("DUREE", "DOSE"), Set.of(UUID.randomUUID()));

        // Act
        Page<AlerteVue> combinees = lectureAlertes().lister(locataire, new CriteresAlertes(filtres, false, Optional.empty(),
                Optional.of(Set.of(premier, second)), AUJOURDHUI, new Pagination(1, 20)));

        // Assert
        assertThat(combinees.elements()).extracting(AlerteVue::id).containsExactly(urgente.id().valeur(), moyenne.id().valeur());
        assertThat(lectureAlertes().lister(locataire, new CriteresAlertes(filtres, false, Optional.empty(), Optional.of(Set.of(second)),
                AUJOURDHUI, new Pagination(1, 20))).elements()).extracting(AlerteVue::id).containsExactly(moyenne.id().valeur());
        assertThat(lectureAlertes().lister(locataire, new CriteresAlertes(filtres, false, Optional.empty(), Optional.of(Set.of()),
                AUJOURDHUI, new Pagination(1, 20))).total()).isZero();
        assertThat(lectureAlertes().lister(locataire, new CriteresAlertes(new FiltresAlertes(Set.of(), Set.of(), Set.of("INCONNUE"),
                Set.of()), false, Optional.empty(), Optional.empty(), AUJOURDHUI, new Pagination(1, 20))).total()).isZero();
        assertThat(lectureAlertes().lister(new LocataireId(UUID.randomUUID()), new CriteresAlertes(filtres, false, Optional.empty(),
                Optional.of(Set.of(premier, second)), AUJOURDHUI, new Pagination(1, 20))).total()).isZero();
    }

    @Test
    default void doitRendreLesCodesDesReglesDuTenantParCode() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        regleEnregistree(locataire, "DUREE");
        regleEnregistree(locataire, "AUTRE");

        // Act
        List<CodeRegleVue> codes = lectureRegles().codes(locataire);

        // Assert
        assertThat(codes).extracting(CodeRegleVue::code).containsExactly("AUTRE", "DUREE");
        assertThat(codes.getFirst().libelles()).isNotEmpty();
        assertThat(lectureRegles().codes(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitPublierLesAlertesOuvertesDUnUsagerEtUneAlerteParIdentifiantDansSonTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        RegleDepistage regle = regleEnregistree(locataire, "DUREE");
        RegleDepistage autre = regleEnregistree(locataire, "AUTRE");
        Alerte ouverte = alerteEnregistree(locataire, patient, regle, 2);
        Alerte close = alerteEnregistree(locataire, patient, autre, 1);
        close.traiter(AUJOURDHUI, modification(close, REDACTEUR));
        alertes().enregistrer(close);

        // Act
        Page<AlertePublieeVue> ouvertes = alertesUsagers().ouvertes(locataire, patient.valeur().toString(), new Pagination(1, 20));

        // Assert
        assertThat(ouvertes.elements()).extracting(AlertePublieeVue::id).containsExactly(ouverte.id().valeur());
        assertThat(alertesUsagers().parId(locataire, close.id().valeur().toString())).map(AlertePublieeVue::etat)
                .contains("TRAITEE");
        assertThat(alertesUsagers().parId(new LocataireId(UUID.randomUUID()), close.id().valeur().toString())).isEmpty();
        assertThat(alertesUsagers().parId(locataire, "pas-un-identifiant")).isEmpty();
        assertThat(alertesUsagers().ouvertes(locataire, "pas-un-identifiant", new Pagination(1, 20)).elements()).isEmpty();
    }

    @Test
    default void doitGarderLeConstatDuDepistageQuandUnePersonneAgitSurLaVersionQuElleALue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        RegleDepistage regle = regleEnregistree(locataire, "DUREE");
        Alerte lue = alerteEnregistree(locataire, patient, regle, 1);
        enTransaction(() -> {
            Alerte ouverte = alertes().verrouiller(locataire, patient, regle.id()).ouverte().orElseThrow();
            ouverte.constater(new Emission(2, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("P1", 1),
                    new Motif("decision.motif.duree-depassee", Map.of("molecule", "MERO", "jours", "12")), SUGGESTION), AUJOURDHUI,
                    MAINTENANT.plusSeconds(60));
            alertes().enregistrer(ouverte);
            return ouverte;
        });
        lue.marquerVue(modification(lue, REDACTEUR));

        // Act
        alertes().enregistrer(lue);

        // Assert
        assertThat(alertes().parId(locataire, lue.id())).hasValueSatisfying(relue -> {
            assertThat(relue.suivi().etat()).isEqualTo(EtatAlerte.VUE);
            assertThat(relue.emission().versionRegle()).isEqualTo(2);
            assertThat(relue.emission().motif().arguments()).containsEntry("jours", "12");
            assertThat(relue.suivi().constateLe()).isEqualTo(MAINTENANT.plusSeconds(60));
            assertThat(relue.revision().version()).isEqualTo(VersionAgregat.INITIALE.suivante());
        });
    }
}
