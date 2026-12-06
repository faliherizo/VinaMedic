package ca.vinaitsolution.vinamedic.decision.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.DeclarerAlerteImpertinenteCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.MarquerAlerteVueCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.ReporterAlerteCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.DeclarerAlerteImpertinenteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.MarquerAlerteVueGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReporterAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireAlerteRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.ListerAlertesRequete;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.LireAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire.ListerAlertesGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.service.UnitesAutorisees;
import ca.vinaitsolution.vinamedic.decision.application.service.UsagersDesUnites;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.FiltresAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.AlertesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejourRepositoryMemoire;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejoursEnCoursMemoire;
import ca.vinaitsolution.vinamedic.suivi.doublure.StructureMemoire;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.approuvee;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Gestionnaires des alertes (EF-11) : vue, report, impertinence sur la version lue ; liste filtrée et lecture. */
class AlertesGestionnairesTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final ReglesMemoire regles = new ReglesMemoire();
    private final AlertesMemoire alertes = new AlertesMemoire(regles);
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final Alerte alerte = enregistree();

    private Alerte enregistree() {
        RegleDepistage regle = approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        regles.ajouter(regle);
        Alerte emise = DecisionFabrique.alerte(locataire, patient, regle.id());
        alertes.ajouter(emise);
        return emise;
    }

    @Test
    void doitMarquerVueEtRendreLaNouvelleVersion() {
        // Act
        VersionAgregat version = new MarquerAlerteVueGestionnaire(alertes, horloge).traiter(new MarquerAlerteVueCommande(locataire,
                alerte.id(), VersionAgregat.INITIALE, REDACTEUR));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
        assertThat(alertes.parId(locataire, alerte.id())).map(lue -> lue.suivi().etat()).contains(EtatAlerte.VUE);
    }

    @Test
    void doitReporterALaDateChoisie() {
        // Act
        new ReporterAlerteGestionnaire(alertes, horloge).traiter(new ReporterAlerteCommande(locataire, alerte.id(),
                AUJOURDHUI.plusDays(2), VersionAgregat.INITIALE, REDACTEUR));

        // Assert
        assertThat(alertes.parId(locataire, alerte.id())).map(lue -> lue.suivi().reporteeAu())
                .contains(Optional.of(AUJOURDHUI.plusDays(2)));
    }

    @Test
    void doitDeclarerImpertinenteAvecSonMotif() {
        // Act
        new DeclarerAlerteImpertinenteGestionnaire(alertes, horloge).traiter(new DeclarerAlerteImpertinenteCommande(locataire,
                alerte.id(), "Prophylaxie", VersionAgregat.INITIALE, REDACTEUR));

        // Assert
        assertThat(alertes.historique(alerte.id())).last().satisfies(transition -> assertThat(transition.motif())
                .contains("Prophylaxie"));
    }

    @Test
    void doitTenirPourIntrouvableLAlerteDUnAutreTenantPourLaVue() {
        // Act & Assert
        assertThatThrownBy(() -> new MarquerAlerteVueGestionnaire(alertes, horloge).traiter(new MarquerAlerteVueCommande(
                new LocataireId(UUID.randomUUID()), alerte.id(), VersionAgregat.INITIALE, REDACTEUR)))
                .isInstanceOf(AlerteIntrouvable.class);
    }

    @Test
    void doitTenirPourIntrouvableUneAlerteInconnueAuReport() {
        // Act & Assert
        assertThatThrownBy(() -> new ReporterAlerteGestionnaire(alertes, horloge).traiter(new ReporterAlerteCommande(locataire,
                new AlerteId(UUID.randomUUID()), AUJOURDHUI.plusDays(1), VersionAgregat.INITIALE, REDACTEUR)))
                .isInstanceOf(AlerteIntrouvable.class);
    }

    @Test
    void doitTenirPourIntrouvableUneAlerteInconnueALImpertinence() {
        // Act & Assert
        assertThatThrownBy(() -> new DeclarerAlerteImpertinenteGestionnaire(alertes, horloge).traiter(
                new DeclarerAlerteImpertinenteCommande(locataire, new AlerteId(UUID.randomUUID()), "motif", VersionAgregat.INITIALE,
                        REDACTEUR))).isInstanceOf(AlerteIntrouvable.class);
    }

    @Test
    void doitListerLesNouvellesDuJourAuJourDeLHorloge() {
        // Arrange
        ListerAlertesGestionnaire liste = new ListerAlertesGestionnaire(alertes, new UsagersDesUnites(new SejoursEnCoursMemoire(
                new SejourRepositoryMemoire()), ignore -> Set.of(), new UnitesAutorisees(new StructureMemoire(locataire),
                permission -> Optional.empty(), "decision.alertes.lire")), horloge);

        // Act
        Page<AlerteVue> page = liste.traiter(new ListerAlertesRequete(locataire, new FiltresAlertes(Set.of(EtatAlerte.NOUVELLE),
                Set.of("URGENTE"), Set.of(), Set.of()), true, Optional.of(patient), new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.estNouvelleDuJour()).isTrue();
            assertThat(vue.regle().code()).isEqualTo("DUREE");
        });
    }

    @Test
    void doitLireUneAlerteDuTenant() {
        // Act
        Optional<AlerteVue> vue = new LireAlerteGestionnaire(alertes, horloge).traiter(new LireAlerteRequete(locataire, alerte.id()));

        // Assert
        assertThat(vue).map(AlerteVue::version).contains(0L);
    }
}
