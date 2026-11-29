package ca.vinaitsolution.vinamedic.suivi.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.application.commande.InscrireUsagerListeCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.ModifierUsagerListeCommande;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.InscrireUsagerListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire.ModifierUsagerListeGestionnaire;
import ca.vinaitsolution.vinamedic.suivi.application.vue.EntreeListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.EntreeIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListePleine;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.UsagerDejaInscrit;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.SaisieEntree;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import ca.vinaitsolution.vinamedic.suivi.doublure.AtelierListes;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.COLLEGUE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.entree;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.liste;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Ajout, annotation, retrait et réinscription d'un usager dans une liste (EF-09, CA-2, CA-3, CA-9). */
class EntreesListeTravailTest {

    private final AtelierListes atelier = new AtelierListes();
    private final ListeTravail liste = liste(atelier.locataire, "Personnelle", PorteeListe.personnelle());
    private final InscrireUsagerListeGestionnaire inscription = new InscrireUsagerListeGestionnaire(atelier.portee, atelier.depots,
            atelier.usagers, atelier.horloge);
    private final ModifierUsagerListeGestionnaire modification = new ModifierUsagerListeGestionnaire(atelier.portee, atelier.depots,
            atelier.horloge, atelier.usagers);

    @Test
    void doitAjouterUnUsagerDuTenantAvecSonAnnotation() {
        // Arrange
        atelier.depots.ajouter(liste);
        UUID usager = atelier.usagerSansSejour();

        // Act
        EntreeListeVue entree = inscription.traiter(commande(usager, new SaisieEntree(false, Optional.of(new Annotation("Revoir")))));

        // Assert
        assertThat(entree.patientId()).isEqualTo(usager);
        assertThat(entree.estRetire()).isFalse();
        assertThat(entree.annotation()).contains("Revoir");
        assertThat(entree.version()).isZero();
        assertThat(entree.toString()).doesNotContain("Revoir");
    }

    @Test
    void doitTenirPourIntrouvableUnUsagerInconnuDuTenant() {
        // Arrange
        atelier.depots.ajouter(liste);
        InscrireUsagerListeCommande commande = commande(UUID.randomUUID(), new SaisieEntree(false, Optional.empty()));

        // Act & Assert
        assertThatThrownBy(() -> inscription.traiter(commande)).isInstanceOf(PatientInconnu.class);
    }

    @Test
    void doitRefuserDAjouterUnUsagerDejaInscrit() {
        // Arrange
        atelier.depots.ajouter(liste);
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(entree(liste, usager, false, null));
        InscrireUsagerListeCommande commande = commande(usager, new SaisieEntree(false, Optional.empty()));

        // Act & Assert
        assertThatThrownBy(() -> inscription.traiter(commande)).isInstanceOf(UsagerDejaInscrit.class);
    }

    @Test
    void doitReinscrireUnUsagerRetireSurLaVersionCouranteDeSonEntree() {
        // Arrange
        atelier.depots.ajouter(liste);
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(entree(liste, usager, true, "Gardée"));

        // Act
        EntreeListeVue entree = inscription.traiter(commande(usager, new SaisieEntree(false, Optional.empty())));

        // Assert
        assertThat(entree.estRetire()).isFalse();
        assertThat(entree.annotation()).contains("Gardée");
        assertThat(entree.version()).isEqualTo(1);
    }

    @Test
    void doitRefuserUneCinqCentUniemeEntree() {
        // Arrange
        atelier.depots.ajouter(liste);
        IntStream.range(0, EntreeListe.MAXIMUM_PAR_LISTE).forEach(rang -> atelier.depots.ajouter(entree(liste, UUID.randomUUID(), true,
                null)));
        InscrireUsagerListeCommande commande = commande(atelier.usagerSansSejour(), new SaisieEntree(false, Optional.empty()));

        // Act & Assert
        assertThatThrownBy(() -> inscription.traiter(commande)).isInstanceOf(ListePleine.class);
    }

    @Test
    void doitAnnoterEtRetirerUnUsagerSurLaVersionLue() {
        // Arrange
        atelier.depots.ajouter(liste);
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(entree(liste, usager, false, null));

        // Act
        VersionAgregat version = modification.traiter(new ModifierUsagerListeCommande(atelier.locataire, liste.id(),
                new UsagerRef(usager), new SaisieEntree(true, Optional.of(new Annotation("Sorti du protocole"))), VersionAgregat.INITIALE,
                COLLEGUE));

        // Assert
        assertThat(version).isEqualTo(new VersionAgregat(1));
        EntreeListe relue = atelier.depots.parCle(new EntreeListe.Cle(atelier.locataire, liste.id(), new UsagerRef(usager)))
                .orElseThrow();
        assertThat(relue.estRetiree()).isTrue();
        assertThat(relue.revision().auteur()).contains(COLLEGUE);
    }

    @Test
    void doitRefuserUneAnnotationConcurrente() {
        // Arrange
        atelier.depots.ajouter(liste);
        UUID usager = atelier.usagerSansSejour();
        atelier.depots.ajouter(entree(liste, usager, false, null));
        ModifierUsagerListeCommande perimee = new ModifierUsagerListeCommande(atelier.locataire, liste.id(), new UsagerRef(usager),
                new SaisieEntree(false, Optional.empty()), new VersionAgregat(5), COLLEGUE);

        // Act & Assert
        assertThatThrownBy(() -> modification.traiter(perimee)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitTenirPourIntrouvableLaModificationDUnUsagerSansEntree() {
        // Arrange
        atelier.depots.ajouter(liste);
        ModifierUsagerListeCommande commande = new ModifierUsagerListeCommande(atelier.locataire, liste.id(),
                new UsagerRef(atelier.usagerSansSejour()), new SaisieEntree(true, Optional.empty()), VersionAgregat.INITIALE, COLLEGUE);

        // Act & Assert
        assertThatThrownBy(() -> modification.traiter(commande)).isInstanceOf(EntreeIntrouvable.class);
    }

    @Test
    void doitTenirPourIntrouvableLAjoutDUnUsagerHorsDeLaPorteeDInstallation() {
        // Arrange
        atelier.depots.ajouter(liste);
        var medecine = atelier.structure.unite("Hôpital de Sept-Îles", "Médecine");
        var chirurgie = atelier.structure.unite("Hôpital de Baie-Comeau", "Chirurgie");
        UUID ailleurs = atelier.admettre(chirurgie.id(), chirurgie.installationId(), "2026-11-10T09:00", AtelierListes.Clinique.AUCUNE);
        atelier.restreindreA(medecine.installationId());
        InscrireUsagerListeCommande commande = commande(ailleurs, new SaisieEntree(false, Optional.empty()));

        // Act & Assert
        assertThatThrownBy(() -> inscription.traiter(commande)).isInstanceOf(PatientInconnu.class);
    }

    @Test
    void doitTenirPourIntrouvableLaModificationDUnUsagerHorsDeLaPorteeDInstallation() {
        // Arrange
        atelier.depots.ajouter(liste);
        var medecine = atelier.structure.unite("Hôpital de Sept-Îles", "Médecine");
        var chirurgie = atelier.structure.unite("Hôpital de Baie-Comeau", "Chirurgie");
        UUID ailleurs = atelier.admettre(chirurgie.id(), chirurgie.installationId(), "2026-11-10T09:00", AtelierListes.Clinique.AUCUNE);
        atelier.depots.ajouter(entree(liste, ailleurs, false, null));
        atelier.restreindreA(medecine.installationId());
        ModifierUsagerListeCommande commande = new ModifierUsagerListeCommande(atelier.locataire, liste.id(), new UsagerRef(ailleurs),
                new SaisieEntree(true, Optional.empty()), VersionAgregat.INITIALE, COLLEGUE);

        // Act & Assert
        assertThatThrownBy(() -> modification.traiter(commande)).isInstanceOf(PatientInconnu.class);
    }

    @Test
    void doitAjouterUnUsagerDontLeDernierSejourEstDansLaPortee() {
        // Arrange
        atelier.depots.ajouter(liste);
        var medecine = atelier.structure.unite("Hôpital de Sept-Îles", "Médecine");
        UUID present = atelier.admettre(medecine.id(), medecine.installationId(), "2026-11-10T09:00", AtelierListes.Clinique.AUCUNE);
        atelier.restreindreA(medecine.installationId());

        // Act
        EntreeListeVue entree = inscription.traiter(commande(present, new SaisieEntree(false, Optional.empty())));

        // Assert
        assertThat(entree.patientId()).isEqualTo(present);
    }

    @Test
    void doitTenirPourIntrouvableUnUsagerSansSejourPourUnUtilisateurRestreint() {
        // Arrange
        atelier.depots.ajouter(liste);
        var medecine = atelier.structure.unite("Hôpital de Sept-Îles", "Médecine");
        UUID sansSejour = atelier.usagerSansSejour();
        atelier.restreindreA(medecine.installationId());
        InscrireUsagerListeCommande commande = commande(sansSejour, new SaisieEntree(false, Optional.empty()));

        // Act & Assert
        assertThatThrownBy(() -> inscription.traiter(commande)).isInstanceOf(PatientInconnu.class);
    }

    @Test
    void doitTenirPourIntrouvableUnUsagerInconnuPourUnUtilisateurRestreint() {
        // Arrange
        atelier.depots.ajouter(liste);
        atelier.restreindreA(atelier.structure.unite("Hôpital de Sept-Îles", "Médecine").installationId());
        InscrireUsagerListeCommande commande = commande(UUID.randomUUID(), new SaisieEntree(false, Optional.empty()));

        // Act & Assert
        assertThatThrownBy(() -> inscription.traiter(commande)).isInstanceOf(PatientInconnu.class);
    }

    private InscrireUsagerListeCommande commande(UUID usager, SaisieEntree saisie) {
        return new InscrireUsagerListeCommande(atelier.locataire, liste.id(), new UsagerRef(usager), saisie, PHARMACIENNE);
    }
}
