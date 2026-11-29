package ca.vinaitsolution.vinamedic.suivi.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.application.port.ListeTravailLecture;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.EntreeIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListeTravailIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.NomListeDejaUtilise;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviDejaPrisEnCharge;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.UsagerDejaInscrit;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.ListeTravailRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.SaisieEntree;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.COLLEGUE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.entree;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.liste;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.par;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.suivi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Contrat des dépôts du module suivi (VM-09), exécuté contre la doublure et contre les adaptateurs JPA (LSP) : unicité du nom par
 * tenant, une entrée par liste × usager, un suivi par usager, écriture conditionnelle nommant l'auteur (ADR 0040), tenant étanche.
 */
public interface DepotsSuiviContrat {

    ListeTravailRepository listes();

    ListeTravailLecture lecture();

    EntreeListeRepository entrees();

    SuiviUsagerRepository suivis();

    @Test
    default void doitAjouterPuisRenommerUneListeSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID unite = UUID.randomUUID();
        ListeTravail liste = liste(locataire, "Médecine 4e", PorteeListe.unite(unite));
        listes().ajouter(liste);
        ListeTravail renommee = liste.renommer(new NomListe("Médecine 4e est"), par(COLLEGUE, liste));

        // Act
        listes().enregistrer(renommee, liste.revision().version());

        // Assert
        ListeTravail relue = listes().parId(locataire, liste.id()).orElseThrow();
        assertThat(relue.nom().valeur()).isEqualTo("Médecine 4e est");
        assertThat(relue.portee()).isEqualTo(PorteeListe.unite(unite));
        assertThat(relue.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(relue.revision().auteur()).contains(COLLEGUE);
        assertThat(listes().parId(new LocataireId(UUID.randomUUID()), liste.id())).isEmpty();
        assertThat(listes().nombre(locataire)).isEqualTo(1);
    }

    @Test
    default void doitRefuserUnRenommageSurUneVersionDepasseeEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ListeTravail liste = liste(locataire, "Cardiologie", PorteeListe.specialite("CARD"));
        listes().ajouter(liste);
        listes().enregistrer(liste.renommer(new NomListe("Cardiologie A"), par(COLLEGUE, liste)), liste.revision().version());
        ListeTravail perimee = liste.renommer(new NomListe("Cardiologie B"), par(PHARMACIENNE, liste));

        // Act & Assert
        assertThatThrownBy(() -> listes().enregistrer(perimee, liste.revision().version()))
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains("collegue"));
    }

    @Test
    default void doitRefuserUnNomDejaPrisDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        listes().ajouter(liste(locataire, "Mes usagers", PorteeListe.personnelle()));
        listes().ajouter(liste(new LocataireId(UUID.randomUUID()), "Mes usagers", PorteeListe.personnelle()));

        // Act & Assert
        assertThatThrownBy(() -> listes().ajouter(liste(locataire, "Mes usagers", PorteeListe.personnelle())))
                .isInstanceOf(NomListeDejaUtilise.class);
    }

    @Test
    default void doitRefuserDeRenommerVersUnNomPris() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        listes().ajouter(liste(locataire, "Pris", PorteeListe.personnelle()));
        ListeTravail liste = liste(locataire, "Libre", PorteeListe.personnelle());
        listes().ajouter(liste);
        ListeTravail renommee = liste.renommer(new NomListe("Pris"), par(PHARMACIENNE, liste));

        // Act & Assert
        assertThatThrownBy(() -> listes().enregistrer(renommee, liste.revision().version())).isInstanceOf(NomListeDejaUtilise.class);
    }

    @Test
    default void doitTenirPourIntrouvableLeRenommageDUneListeAbsente() {
        // Arrange
        ListeTravail absente = liste(new LocataireId(UUID.randomUUID()), "Absente", PorteeListe.personnelle());
        ListeTravail renommee = absente.renommer(new NomListe("Autre"), par(PHARMACIENNE, absente));

        // Act & Assert
        assertThatThrownBy(() -> listes().enregistrer(renommee, absente.revision().version()))
                .isInstanceOf(ListeTravailIntrouvable.class);
    }

    @Test
    default void doitListerParNomEtNeGarderQueLesListesDesUnitesVisibles() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID visible = UUID.randomUUID();
        listes().ajouter(liste(locataire, "C — unité cachée", PorteeListe.unite(UUID.randomUUID())));
        listes().ajouter(liste(locataire, "B — unité visible", PorteeListe.unite(visible)));
        listes().ajouter(liste(locataire, "A — spécialité", PorteeListe.specialite("MED")));
        listes().ajouter(liste(locataire, "D — personnelle", PorteeListe.personnelle()));

        // Act
        Page<ListeTravailVue> restreintes = lecture().lister(locataire, Optional.of(Set.of(visible.toString(), "pas-un-uuid")),
                new Pagination(1, 20));

        // Assert
        assertThat(restreintes.elements()).extracting(ListeTravailVue::nom)
                .containsExactly("A — spécialité", "B — unité visible", "D — personnelle");
        assertThat(lecture().lister(locataire, Optional.empty(), new Pagination(2, 3)).elements()).extracting(ListeTravailVue::nom)
                .containsExactly("D — personnelle");
        assertThat(lecture().lister(locataire, Optional.of(Set.of()), new Pagination(1, 20)).total()).isEqualTo(2);
        assertThat(lecture().lister(new LocataireId(UUID.randomUUID()), Optional.empty(), new Pagination(1, 20)).total()).isZero();
    }

    @Test
    default void doitAjouterRelireEtModifierLesEntreesDUneListe() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ListeTravail liste = liste(locataire, "Entrées", PorteeListe.personnelle());
        listes().ajouter(liste);
        EntreeListe premiere = entree(liste, UUID.randomUUID(), false, "Réévaluer à 72 h");
        EntreeListe retiree = entree(liste, UUID.randomUUID(), true, null);
        entrees().ajouter(premiere);
        entrees().ajouter(retiree);
        EntreeListe annotee = premiere.modifier(new SaisieEntree(false, Optional.of(new Annotation("Relais oral demain"))),
                par(COLLEGUE, premiere));

        // Act
        entrees().enregistrer(annotee, premiere.revision().version());

        // Assert
        assertThat(entrees().deLaListe(locataire, liste.id())).extracting(EntreeListe::usager)
                .containsExactlyInAnyOrder(premiere.usager(), retiree.usager());
        EntreeListe relue = entrees().parCle(premiere.cle()).orElseThrow();
        assertThat(relue.annotation()).map(Annotation::texte).contains("Relais oral demain");
        assertThat(relue.revision().auteur()).contains(COLLEGUE);
        assertThat(entrees().parCle(retiree.cle()).orElseThrow().estRetiree()).isTrue();
        assertThat(entrees().parCle(retiree.cle()).orElseThrow().annotation()).isEmpty();
        assertThat(entrees().nombre(locataire, liste.id())).isEqualTo(2);
        assertThat(entrees().parCle(new EntreeListe.Cle(new LocataireId(UUID.randomUUID()), liste.id(), premiere.usager()))).isEmpty();
    }

    @Test
    default void doitRefuserUneSecondeEntreeDuMemeUsager() {
        // Arrange
        ListeTravail liste = liste(new LocataireId(UUID.randomUUID()), "Doublon", PorteeListe.personnelle());
        listes().ajouter(liste);
        UUID usager = UUID.randomUUID();
        entrees().ajouter(entree(liste, usager, false, null));

        // Act & Assert
        assertThatThrownBy(() -> entrees().ajouter(entree(liste, usager, true, null))).isInstanceOf(UsagerDejaInscrit.class);
    }

    @Test
    default void doitRefuserUneCinqCentUniemeEntree() {
        // Arrange
        ListeTravail liste = liste(new LocataireId(UUID.randomUUID()), "Pleine", PorteeListe.personnelle());
        listes().ajouter(liste);
        java.util.stream.IntStream.range(0, EntreeListe.MAXIMUM_PAR_LISTE)
                .forEach(rang -> entrees().ajouter(entree(liste, UUID.randomUUID(), true, null)));
        EntreeListe deTrop = entree(liste, UUID.randomUUID(), false, null);

        // Act & Assert
        assertThatThrownBy(() -> entrees().ajouter(deTrop)).isInstanceOf(ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListePleine.class);
    }

    @Test
    default void doitRefuserUneDeuxCentUniemeListe() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        java.util.stream.IntStream.range(0, ListeTravail.MAXIMUM_PAR_TENANT)
                .forEach(rang -> listes().ajouter(liste(locataire, "L" + rang, PorteeListe.personnelle())));
        ListeTravail deTrop = liste(locataire, "De trop", PorteeListe.personnelle());

        // Act & Assert
        assertThatThrownBy(() -> listes().ajouter(deTrop))
                .isInstanceOf(ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListesTropNombreuses.class);
    }

    @Test
    default void doitRefuserUneModificationDEntreeSurUneVersionDepassee() {
        // Arrange
        ListeTravail liste = liste(new LocataireId(UUID.randomUUID()), "Concurrence", PorteeListe.personnelle());
        listes().ajouter(liste);
        EntreeListe entree = entree(liste, UUID.randomUUID(), false, null);
        entrees().ajouter(entree);
        entrees().enregistrer(entree.modifier(new SaisieEntree(true, Optional.empty()), par(COLLEGUE, entree)), entree.revision().version());
        EntreeListe perimee = entree.modifier(new SaisieEntree(false, Optional.of(new Annotation("Trop tard"))), par(PHARMACIENNE, entree));

        // Act & Assert
        assertThatThrownBy(() -> entrees().enregistrer(perimee, entree.revision().version()))
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains("collegue"));
    }

    @Test
    default void doitTenirPourIntrouvableLaModificationDUneEntreeAbsente() {
        // Arrange
        ListeTravail liste = liste(new LocataireId(UUID.randomUUID()), "Sans entrée", PorteeListe.personnelle());
        listes().ajouter(liste);
        EntreeListe absente = entree(liste, UUID.randomUUID(), false, null);
        EntreeListe modifiee = absente.modifier(new SaisieEntree(true, Optional.empty()), par(PHARMACIENNE, absente));

        // Act & Assert
        assertThatThrownBy(() -> entrees().enregistrer(modifiee, absente.revision().version())).isInstanceOf(EntreeIntrouvable.class);
    }

    @Test
    default void doitPrendreEnChargePuisTransfererUnSuiviSurLaVersionLue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID usager = UUID.randomUUID();
        SuiviUsager suivi = suivi(locataire, usager, PHARMACIENNE);
        suivis().ajouter(suivi);
        suivis().ajouter(suivi(locataire, UUID.randomUUID(), COLLEGUE));
        SuiviUsager transfere = suivi.transferer(COLLEGUE, par(PHARMACIENNE, suivi)).suivi();

        // Act
        suivis().enregistrer(transfere, suivi.revision().version());

        // Assert
        SuiviUsager relu = suivis().parUsager(locataire, new UsagerRef(usager)).orElseThrow();
        assertThat(relu.responsable()).isEqualTo(COLLEGUE);
        assertThat(relu.depuis()).isEqualTo(transfere.depuis());
        assertThat(relu.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(suivis().desUsagers(locataire, Set.of(new UsagerRef(usager), new UsagerRef(UUID.randomUUID()))))
                .extracting(SuiviUsager::usager).containsExactly(new UsagerRef(usager));
        assertThat(suivis().desUsagers(locataire, Set.of())).isEmpty();
        assertThat(suivis().parUsager(new LocataireId(UUID.randomUUID()), new UsagerRef(usager))).isEmpty();
    }

    @Test
    default void doitRefuserUneSecondePriseEnCharge() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID usager = UUID.randomUUID();
        suivis().ajouter(suivi(locataire, usager, PHARMACIENNE));

        // Act & Assert
        assertThatThrownBy(() -> suivis().ajouter(suivi(locataire, usager, COLLEGUE))).isInstanceOf(SuiviDejaPrisEnCharge.class);
    }

    @Test
    default void doitRefuserUnTransfertSurUneVersionDepasseeEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        SuiviUsager suivi = suivi(locataire, UUID.randomUUID(), PHARMACIENNE);
        suivis().ajouter(suivi);
        suivis().enregistrer(suivi.transferer(COLLEGUE, par(COLLEGUE, suivi)).suivi(), suivi.revision().version());
        SuiviUsager perime = suivi.transferer(new ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur("tierce"),
                par(PHARMACIENNE, suivi)).suivi();

        // Act & Assert
        assertThatThrownBy(() -> suivis().enregistrer(perime, suivi.revision().version()))
                .isInstanceOfSatisfying(ModificationConcurrente.class, refus -> assertThat(refus.sujetAuteur()).contains("collegue"));
    }

    @Test
    default void doitTenirPourIntrouvableLeTransfertDUnSuiviAbsent() {
        // Arrange
        SuiviUsager absent = suivi(new LocataireId(UUID.randomUUID()), UUID.randomUUID(), PHARMACIENNE);
        SuiviUsager transfere = absent.transferer(COLLEGUE, par(PHARMACIENNE, absent)).suivi();

        // Act & Assert
        assertThatThrownBy(() -> suivis().enregistrer(transfere, absent.revision().version())).isInstanceOf(SuiviIntrouvable.class);
    }
}
