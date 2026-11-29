package ca.vinaitsolution.vinamedic.suivi.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.evenement.SuiviTransfere;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.DestinataireIdentique;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.UsagerDejaInscrit;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.Annotation;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NaturePortee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.NomListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.SaisieEntree;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.COLLEGUE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.entree;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.liste;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.par;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.suivi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Règles du domaine des listes de travail et du suivi (VM-09, EF-09, EF-17) : valeurs, listes, entrées, suivis. */
class ListesTravailDomaineTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Test
    void doitRetirerLesEspacesDeBordDuNom() {
        // Act
        NomListe nom = new NomListe("  Médecine 4e est  ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Médecine 4e est");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void doitRefuserUnNomVideEnNommantLeChamp(String vide) {
        // Act & Assert
        assertThatThrownBy(() -> new NomListe(vide)).isInstanceOfSatisfying(ValidationEchouee.class, refus ->
                assertThat(refus.erreurs()).containsExactly(new ErreurChamp("nom", NomListe.INVALIDE)));
    }

    @Test
    void doitRefuserUnNomDePlusDe120Caracteres() {
        // Arrange
        String long121 = "n".repeat(NomListe.LONGUEUR_MAXIMALE + 1);

        // Act & Assert
        assertThatThrownBy(() -> new NomListe(long121)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitConstruireChaquePorteeAvecLaSeuleReferenceDeSaNature() {
        // Arrange
        UUID unite = UUID.randomUUID();

        // Act
        PorteeListe portee = PorteeListe.unite(unite);

        // Assert
        assertThat(portee.nature()).isEqualTo(NaturePortee.UNITE);
        assertThat(portee.unite()).contains(unite);
        assertThat(PorteeListe.specialite("MED").specialite()).contains("MED");
        assertThat(PorteeListe.personnelle().nature()).isEqualTo(NaturePortee.PERSONNELLE);
        assertThat(PorteeListe.personnelle().unite()).isEmpty();
    }

    @Test
    void doitRefuserUnePorteeDUniteSansUnite() {
        // Act & Assert
        assertThatThrownBy(() -> new PorteeListe(NaturePortee.UNITE, Optional.empty(), Optional.empty()))
                .isInstanceOfSatisfying(ValidationEchouee.class, refus ->
                        assertThat(refus.erreurs()).containsExactly(new ErreurChamp("uniteId", PorteeListe.INVALIDE)));
    }

    @Test
    void doitRefuserUnePorteePersonnelleQuiDesigneUneSpecialite() {
        // Act & Assert
        assertThatThrownBy(() -> new PorteeListe(NaturePortee.PERSONNELLE, Optional.empty(), Optional.of("MED")))
                .isInstanceOfSatisfying(ValidationEchouee.class, refus ->
                        assertThat(refus.erreurs()).containsExactly(new ErreurChamp("specialiteCode", PorteeListe.INVALIDE)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"M E D", "<script>", "CODE-DE-PLUS-DE-VINGT-C"})
    void doitRefuserUnCodeDeSpecialiteHorsDeLaFormeAdmise(String code) {
        // Act & Assert
        assertThatThrownBy(() -> PorteeListe.specialite(code)).isInstanceOfSatisfying(ValidationEchouee.class, refus ->
                assertThat(refus.erreurs()).containsExactly(new ErreurChamp("specialiteCode", PorteeListe.SPECIALITE_INVALIDE)));
    }

    @Test
    void doitTenirUneAnnotationBlancheOuAbsentePourAucuneAnnotation() {
        // Act
        Optional<Annotation> blanche = Annotation.saisie(Optional.of("  "));

        // Assert
        assertThat(blanche).isEmpty();
        assertThat(Annotation.saisie(Optional.empty())).isEmpty();
        assertThat(Annotation.saisie(Optional.of("Réévaluer"))).map(Annotation::texte).contains("Réévaluer");
    }

    @Test
    void doitRefuserUneAnnotationDePlusDeMilleCaracteres() {
        // Arrange
        String trop = "a".repeat(Annotation.LONGUEUR_MAXIMALE + 1);

        // Act & Assert
        assertThatThrownBy(() -> new Annotation(trop)).isInstanceOfSatisfying(ValidationEchouee.class, refus ->
                assertThat(refus.erreurs()).containsExactly(new ErreurChamp("annotation", Annotation.TROP_LONGUE)));
    }

    @Test
    void doitRefuserUneAnnotationVideConstruiteDirectement() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Annotation(" "));
    }

    @Test
    void doitMasquerLeTexteDeLAnnotation() {
        // Arrange
        Annotation annotation = new Annotation("Insuffisance rénale connue");

        // Act
        String texte = annotation.toString();

        // Assert
        assertThat(texte).doesNotContain("rénale");
    }

    @Test
    void doitCreerUneListeEnVersionInitialeParSonAuteur() {
        // Act
        ListeTravail liste = liste(locataire, "Cardiologie", PorteeListe.specialite("CARD"));

        // Assert
        assertThat(liste.locataire()).isEqualTo(locataire);
        assertThat(liste.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(liste.revision().auteur()).contains(PHARMACIENNE);
        assertThat(liste.revision().le()).isEqualTo(MAINTENANT);
    }

    @Test
    void doitRenommerUneListeEnGardantSaPortee() {
        // Arrange
        ListeTravail liste = liste(locataire, "Cardio", PorteeListe.specialite("CARD"));

        // Act
        ListeTravail renommee = liste.renommer(new NomListe("Cardiologie"), par(COLLEGUE, liste));

        // Assert
        assertThat(renommee.nom().valeur()).isEqualTo("Cardiologie");
        assertThat(renommee.portee()).isEqualTo(liste.portee());
        assertThat(renommee.id()).isEqualTo(liste.id());
        assertThat(renommee.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRefuserDeRenommerSurUneVersionDepassee() {
        // Arrange
        ListeTravail liste = liste(locataire, "Cardio", PorteeListe.specialite("CARD"));
        Modification perimee = new Modification(new VersionAgregat(4), COLLEGUE, MAINTENANT);

        // Act & Assert
        assertThatThrownBy(() -> liste.renommer(new NomListe("Autre"), perimee)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitInscrireUneEntreeTelleQueSaisie() {
        // Arrange
        ListeTravail liste = liste(locataire, "Entrées", PorteeListe.personnelle());
        UUID usager = UUID.randomUUID();

        // Act
        EntreeListe entree = entree(liste, usager, true, "À revoir");

        // Assert
        assertThat(entree.estRetiree()).isTrue();
        assertThat(entree.annotation()).map(Annotation::texte).contains("À revoir");
        assertThat(entree.usager()).isEqualTo(new UsagerRef(usager));
        assertThat(entree.locataire()).isEqualTo(locataire);
        assertThat(entree.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitModifierLAnnotationEtLeRetraitSurLaVersionLue() {
        // Arrange
        EntreeListe entree = entree(liste(locataire, "Entrées", PorteeListe.personnelle()), UUID.randomUUID(), false, "Ancienne");

        // Act
        EntreeListe modifiee = entree.modifier(new SaisieEntree(true, Optional.empty()), par(COLLEGUE, entree));

        // Assert
        assertThat(modifiee.estRetiree()).isTrue();
        assertThat(modifiee.annotation()).isEmpty();
        assertThat(modifiee.revision().auteur()).contains(COLLEGUE);
    }

    @Test
    void doitReinscrireUnUsagerRetireEnGardantSonAnnotationSiAucuneNEstSaisie() {
        // Arrange
        EntreeListe retiree = entree(liste(locataire, "Entrées", PorteeListe.personnelle()), UUID.randomUUID(), true, "Gardée");

        // Act
        EntreeListe reinscrite = retiree.reinscrire(Optional.empty(), par(COLLEGUE, retiree));

        // Assert
        assertThat(reinscrite.estRetiree()).isFalse();
        assertThat(reinscrite.annotation()).map(Annotation::texte).contains("Gardée");
        assertThat(reinscrite.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitReinscrireUnUsagerRetireAvecLAnnotationSaisie() {
        // Arrange
        EntreeListe retiree = entree(liste(locataire, "Entrées", PorteeListe.personnelle()), UUID.randomUUID(), true, "Ancienne");

        // Act
        EntreeListe reinscrite = retiree.reinscrire(Optional.of(new Annotation("Nouvelle")), par(COLLEGUE, retiree));

        // Assert
        assertThat(reinscrite.annotation()).map(Annotation::texte).contains("Nouvelle");
    }

    @Test
    void doitRefuserDeReinscrireUnUsagerDejaInscrit() {
        // Arrange
        EntreeListe inscrite = entree(liste(locataire, "Entrées", PorteeListe.personnelle()), UUID.randomUUID(), false, null);
        Modification modification = par(COLLEGUE, inscrite);

        // Act & Assert
        assertThatThrownBy(() -> inscrite.reinscrire(Optional.empty(), modification)).isInstanceOf(UsagerDejaInscrit.class)
                .hasMessage(UsagerDejaInscrit.CODE);
    }

    @Test
    void doitPrendreEnChargeUnSuiviEtPublierLaPriseEnChargeSansAncienResponsable() {
        // Arrange
        UUID usager = UUID.randomUUID();

        // Act
        SuiviUsager.Changement changement = SuiviUsager.prendreEnCharge(locataire, new UsagerRef(usager), COLLEGUE,
                new ActionDatee(PHARMACIENNE, MAINTENANT));

        // Assert
        assertThat(changement.suivi().responsable()).isEqualTo(COLLEGUE);
        assertThat(changement.suivi().depuis()).isEqualTo(MAINTENANT);
        assertThat(changement.suivi().revision().auteur()).contains(PHARMACIENNE);
        assertThat(changement.evenement()).isEqualTo(new SuiviTransfere(locataire, PHARMACIENNE, usager, Optional.empty(), COLLEGUE,
                MAINTENANT));
    }

    @Test
    void doitTransfererLeSuiviEtPublierLAncienEtLeNouveauResponsable() {
        // Arrange
        UUID usager = UUID.randomUUID();
        SuiviUsager suivi = suivi(locataire, usager, PHARMACIENNE);
        Modification modification = par(PHARMACIENNE, suivi);

        // Act
        SuiviUsager.Changement changement = suivi.transferer(COLLEGUE, modification);

        // Assert
        assertThat(changement.suivi().responsable()).isEqualTo(COLLEGUE);
        assertThat(changement.suivi().depuis()).isEqualTo(modification.le());
        assertThat(changement.suivi().revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(changement.evenement().de()).contains(PHARMACIENNE);
        assertThat(changement.evenement().vers()).isEqualTo(COLLEGUE);
        assertThat(changement.evenement().patient()).isEqualTo(usager);
    }

    @Test
    void doitRefuserDeTransfererLeSuiviASonResponsable() {
        // Arrange
        SuiviUsager suivi = suivi(locataire, UUID.randomUUID(), PHARMACIENNE);
        Modification modification = par(COLLEGUE, suivi);

        // Act & Assert
        assertThatThrownBy(() -> suivi.transferer(new Acteur("pharmacienne"), modification)).isInstanceOf(DestinataireIdentique.class);
    }

    @Test
    void doitRefuserUnTransfertPrepareSurUneVersionDepassee() {
        // Arrange
        SuiviUsager suivi = suivi(locataire, UUID.randomUUID(), PHARMACIENNE);
        Modification perimee = new Modification(new VersionAgregat(3), COLLEGUE, Instant.EPOCH);

        // Act & Assert
        assertThatThrownBy(() -> suivi.transferer(COLLEGUE, perimee)).isInstanceOf(ModificationConcurrente.class);
    }
}
