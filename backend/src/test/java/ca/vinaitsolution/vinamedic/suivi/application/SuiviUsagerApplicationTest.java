package ca.vinaitsolution.vinamedic.suivi.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.identite.doublure.PersonnesHabiliteesMemoire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.PrendreEnChargeSuiviCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.TransfererSuiviCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.PrendreEnChargeSuiviGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.TransfererSuiviGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireSuiviUsagerRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ListerDestinatairesRequete;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.LireSuiviUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire.ListerDestinatairesGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.vue.DestinataireVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.SuiviUsagerVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.SuiviTransfere;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.DestinataireNonHabilite;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviDejaPrisEnCharge;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import ca.vinaitsolution.vinamedic.suivi.doublure.AtelierListes;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.COLLEGUE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.suivi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Suivi d'un usager (EF-17, CA-7) : lecture, prise en charge, transfert à une personne habilitée, publication pour le journal. */
class SuiviUsagerApplicationTest {

    private final AtelierListes atelier = new AtelierListes();
    private final PersonnesHabiliteesMemoire.Compte collegue = PersonnesHabiliteesMemoire.actif(atelier.locataire, "collegue",
            "Dre Collègue", Set.of(PorteeListes.GERER));
    private final PrendreEnChargeSuiviGestionnaire priseEnCharge = new PrendreEnChargeSuiviGestionnaire(atelier.repertoire,
            atelier.personnes, atelier.ecriture, atelier.horloge);
    private final TransfererSuiviGestionnaire transfert = new TransfererSuiviGestionnaire(atelier.personnes, atelier.ecriture,
            atelier.horloge);
    private final LireSuiviUsagerGestionnaire lecture = new LireSuiviUsagerGestionnaire(atelier.repertoire, atelier.depots,
            atelier.annuaire);

    @Test
    void doitPrendreEnChargeLeSuiviPourSoiEtLePublier() {
        // Arrange
        UUID usager = atelier.usagerSansSejour();

        // Act
        VersionAgregat version = priseEnCharge.traiter(new PrendreEnChargeSuiviCommande(atelier.locataire, new UsagerRef(usager),
                Optional.empty(), PHARMACIENNE));

        // Assert
        assertThat(version).isEqualTo(VersionAgregat.INITIALE);
        assertThat(atelier.depots.parUsager(atelier.locataire, new UsagerRef(usager)).orElseThrow().responsable())
                .isEqualTo(PHARMACIENNE);
        assertThat(atelier.publies).containsExactly(new SuiviTransfere(atelier.locataire, PHARMACIENNE, usager, Optional.empty(),
                PHARMACIENNE, MAINTENANT));
    }

    @Test
    void doitConfierLaPriseEnChargeAUnePersonneHabilitee() {
        // Arrange
        atelier.personnes.inscrire(collegue);
        UUID usager = atelier.usagerSansSejour();

        // Act
        priseEnCharge.traiter(new PrendreEnChargeSuiviCommande(atelier.locataire, new UsagerRef(usager),
                Optional.of(collegue.personne().id().toString()), PHARMACIENNE));

        // Assert
        assertThat(atelier.depots.parUsager(atelier.locataire, new UsagerRef(usager)).orElseThrow().responsable()).isEqualTo(COLLEGUE);
    }

    @Test
    void doitRefuserDeConfierLaPriseEnChargeAUnePersonneNonHabilitee() {
        // Arrange
        atelier.personnes.inscrire(PersonnesHabiliteesMemoire.actif(atelier.locataire, "gestionnaire", "Gestion", Set.of("audit.lire")));
        UUID usager = atelier.usagerSansSejour();
        PrendreEnChargeSuiviCommande commande = new PrendreEnChargeSuiviCommande(atelier.locataire, new UsagerRef(usager),
                Optional.of(UUID.randomUUID().toString()), PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> priseEnCharge.traiter(commande)).isInstanceOf(DestinataireNonHabilite.class);
    }

    @Test
    void doitTenirPourIntrouvableLaPriseEnChargeDUnUsagerInconnu() {
        // Arrange
        PrendreEnChargeSuiviCommande commande = new PrendreEnChargeSuiviCommande(atelier.locataire, new UsagerRef(UUID.randomUUID()),
                Optional.empty(), PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> priseEnCharge.traiter(commande)).isInstanceOf(PatientInconnu.class);
    }

    @Test
    void doitRefuserUneSecondePriseEnChargeSansRienPublier() {
        // Arrange
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(suivi(atelier.locataire, usager, COLLEGUE));
        PrendreEnChargeSuiviCommande commande = new PrendreEnChargeSuiviCommande(atelier.locataire, new UsagerRef(usager),
                Optional.empty(), PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> priseEnCharge.traiter(commande)).isInstanceOf(SuiviDejaPrisEnCharge.class);
    }

    @Test
    void doitTransfererLeSuiviSurLaVersionLueEtPublierLAncienResponsable() {
        // Arrange
        atelier.personnes.inscrire(collegue);
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(suivi(atelier.locataire, usager, PHARMACIENNE));

        // Act
        VersionAgregat version = transfert.traiter(new TransfererSuiviCommande(atelier.locataire, new UsagerRef(usager),
                collegue.personne().id().toString(), VersionAgregat.INITIALE, PHARMACIENNE));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
        assertThat(atelier.depots.parUsager(atelier.locataire, new UsagerRef(usager)).orElseThrow().responsable()).isEqualTo(COLLEGUE);
        assertThat(atelier.publies).singleElement().isInstanceOfSatisfying(SuiviTransfere.class, evenement -> {
            assertThat(evenement.de()).contains(PHARMACIENNE);
            assertThat(evenement.vers()).isEqualTo(COLLEGUE);
        });
    }

    @Test
    void doitRefuserUnTransfertConcurrent() {
        // Arrange
        atelier.personnes.inscrire(collegue);
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(suivi(atelier.locataire, usager, PHARMACIENNE));
        TransfererSuiviCommande perimee = new TransfererSuiviCommande(atelier.locataire, new UsagerRef(usager),
                collegue.personne().id().toString(), new VersionAgregat(2), PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> transfert.traiter(perimee)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitRefuserUnTransfertAUnDestinataireNonHabilite() {
        // Arrange
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(suivi(atelier.locataire, usager, PHARMACIENNE));
        TransfererSuiviCommande commande = new TransfererSuiviCommande(atelier.locataire, new UsagerRef(usager),
                UUID.randomUUID().toString(), VersionAgregat.INITIALE, PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> transfert.traiter(commande)).isInstanceOf(DestinataireNonHabilite.class);
    }

    @Test
    void doitTenirPourIntrouvableLeTransfertDUnUsagerNonSuivi() {
        // Arrange
        TransfererSuiviCommande commande = new TransfererSuiviCommande(atelier.locataire, new UsagerRef(UUID.randomUUID()),
                UUID.randomUUID().toString(), VersionAgregat.INITIALE, PHARMACIENNE);

        // Act & Assert
        assertThatThrownBy(() -> transfert.traiter(commande)).isInstanceOf(SuiviIntrouvable.class);
    }

    @Test
    void doitLireLeResponsableDuSuiviEtReconnaitreLeLecteur() {
        // Arrange
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(suivi(atelier.locataire, usager, PHARMACIENNE));
        atelier.annuaire.inscrire(atelier.locataire, "pharmacienne", "Pharm. Unité");

        // Act
        SuiviUsagerVue suivi = lecture.traiter(new LireSuiviUsagerRequete(atelier.locataire, new UsagerRef(usager), PHARMACIENNE))
                .orElseThrow();

        // Assert
        assertThat(suivi).isEqualTo(new SuiviUsagerVue(true, Optional.of("Pharm. Unité"), true, Optional.of(MAINTENANT),
                Optional.of(0L)));
        assertThat(lecture.traiter(new LireSuiviUsagerRequete(atelier.locataire, new UsagerRef(usager), new Acteur("autre")))
                .orElseThrow().estMoi()).isFalse();
    }

    @Test
    void doitRendreAucunSuiviPourUnUsagerNonSuiviEtRienPourUnUsagerInconnu() {
        // Arrange
        UUID usager = atelier.usagerSansSejour();

        // Act
        Optional<SuiviUsagerVue> suivi = lecture.traiter(new LireSuiviUsagerRequete(atelier.locataire, new UsagerRef(usager),
                PHARMACIENNE));

        // Assert
        assertThat(suivi).contains(SuiviUsagerVue.AUCUN);
        assertThat(lecture.traiter(new LireSuiviUsagerRequete(atelier.locataire, new UsagerRef(UUID.randomUUID()), PHARMACIENNE)))
                .isEmpty();
    }

    @Test
    void doitListerLesDestinatairesHabilitesSansLeurSujet() {
        // Arrange
        atelier.personnes.inscrire(collegue);
        ListerDestinatairesGestionnaire destinataires = new ListerDestinatairesGestionnaire(atelier.personnes);

        // Act
        Page<DestinataireVue> page = destinataires.traiter(new ListerDestinatairesRequete(atelier.locataire, new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).containsExactly(new DestinataireVue(collegue.personne().id(), "Dre Collègue"));
    }
}
