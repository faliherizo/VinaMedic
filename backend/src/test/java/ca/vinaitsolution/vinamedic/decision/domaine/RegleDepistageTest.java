package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ApprobationParLAuteur;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.BrouillonEnCours;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.DateEffetDepassee;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VersionIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VersionNonBrouillon;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VersionsEpuisees;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.StatutVersion;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.APPROBATEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.approuvee;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.brouillon;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Règle de dépistage versionnée (EF-19, EF-23) : brouillon, quatre yeux, date d'effet non rétroactive, version en vigueur. */
class RegleDepistageTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Test
    void doitCreerLaRegleAvecUnPremierBrouillonALaRevisionInitiale() {
        // Act
        RegleDepistage regle = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));

        // Assert
        assertThat(regle.versions()).singleElement().satisfies(version -> {
            assertThat(version.numero()).isEqualTo(1);
            assertThat(version.statut()).isEqualTo(StatutVersion.BROUILLON);
            assertThat(version.redaction().par()).isEqualTo(REDACTEUR);
        });
        assertThat(regle.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(regle.versionEnVigueurLe(AUJOURDHUI)).isEmpty();
        assertThat(regle.locataire()).isEqualTo(locataire);
        assertThat(regle.identite().code().valeur()).isEqualTo("DUREE");
        assertThat(regle.libelles().francais()).isEqualTo("Durée de traitement");
    }

    @Test
    void doitRefuserUneDateDEffetAnterieureAAujourdhui() {
        // Act & Assert
        assertThatThrownBy(() -> brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI.minusDays(1))))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp("effetDu", RegleDepistage.DATE_EFFET_PASSEE)));
    }

    @Test
    void doitRefuserLApprobationParLAuteurDuBrouillon() {
        // Arrange
        RegleDepistage regle = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));

        // Act & Assert
        assertThatThrownBy(() -> regle.approuver(1, AUJOURDHUI, modification(regle, REDACTEUR)))
                .isInstanceOf(ApprobationParLAuteur.class);
    }

    @Test
    void doitRefuserLApprobationDUnBrouillonDontLaDateDEffetEstPassee() {
        // Arrange
        RegleDepistage regle = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));

        // Act & Assert
        assertThatThrownBy(() -> regle.approuver(1, AUJOURDHUI.plusDays(1), modification(regle, APPROBATEUR)))
                .isInstanceOf(DateEffetDepassee.class);
    }

    @Test
    void doitAppliquerLaVersionApprouveeDesSaDateDEffet() {
        // Arrange
        RegleDepistage regle = approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        regle.rediger(dureeMax(5, AUJOURDHUI.plusDays(10)), AUJOURDHUI, modification(regle, REDACTEUR));

        // Act
        regle.approuver(2, AUJOURDHUI, modification(regle, APPROBATEUR));

        // Assert
        assertThat(regle.versionEnVigueurLe(AUJOURDHUI.plusDays(9))).map(VersionRegle::numero).contains(1);
        assertThat(regle.versionEnVigueurLe(AUJOURDHUI.plusDays(10))).map(VersionRegle::numero).contains(2);
        assertThat(regle.versionEnVigueurLe(AUJOURDHUI.minusDays(1))).isEmpty();
        assertThat(regle.revision().version()).isEqualTo(new VersionAgregat(3));
        assertThat(regle.version(2).decision()).map(signature -> signature.par()).contains(APPROBATEUR);
    }

    @Test
    void doitPreferALaMemeDateLaVersionDePlusGrandNumero() {
        // Arrange
        RegleDepistage regle = approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        regle.rediger(dureeMax(3, AUJOURDHUI), AUJOURDHUI, modification(regle, REDACTEUR));

        // Act
        regle.approuver(2, AUJOURDHUI, modification(regle, APPROBATEUR));

        // Assert
        assertThat(regle.versionEnVigueurLe(AUJOURDHUI)).map(VersionRegle::numero).contains(2);
    }

    @Test
    void doitRetirerLaRegleAvecUneVersionInactive() {
        // Arrange
        RegleDepistage regle = approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        regle.rediger(new ContenuRegle(TypeCritere.DUREE_DEPASSEE, Parametres.AUCUN, "URGENTE", AUJOURDHUI.plusDays(1), SUGGESTION,
                0, false), AUJOURDHUI, modification(regle, REDACTEUR));

        // Act
        regle.approuver(2, AUJOURDHUI, modification(regle, APPROBATEUR));

        // Assert
        assertThat(regle.versionEnVigueurLe(AUJOURDHUI)).map(VersionRegle::numero).contains(1);
        assertThat(regle.versionEnVigueurLe(AUJOURDHUI.plusDays(1))).isEmpty();
    }

    @Test
    void doitRefuserUnSecondBrouillonTantQueLePremierAttendSaDecision() {
        // Arrange
        RegleDepistage regle = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));

        // Act & Assert
        assertThatThrownBy(() -> regle.rediger(dureeMax(5, AUJOURDHUI), AUJOURDHUI, modification(regle, REDACTEUR)))
                .isInstanceOf(BrouillonEnCours.class);
    }

    @Test
    void doitRefuserUnBrouillonDateDAvantAujourdhui() {
        // Arrange
        RegleDepistage regle = approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI));

        // Act & Assert
        assertThatThrownBy(() -> regle.rediger(dureeMax(5, AUJOURDHUI), AUJOURDHUI.plusDays(1), modification(regle, REDACTEUR)))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneCentUniemeVersion() {
        // Arrange
        List<VersionRegle> cent = IntStream.rangeClosed(1, 100).mapToObj(numero -> VersionRegle.brouillon(numero,
                dureeMax(7, AUJOURDHUI), new Signature(REDACTEUR, MAINTENANT)).refusee(new Signature(APPROBATEUR, MAINTENANT), "non"))
                .toList();
        RegleDepistage modele = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        RegleDepistage regle = new RegleDepistage(modele.identite(), modele.libelles(), cent, modele.revision());

        // Act & Assert
        assertThatThrownBy(() -> regle.rediger(dureeMax(5, AUJOURDHUI), AUJOURDHUI, modification(regle, REDACTEUR)))
                .isInstanceOf(VersionsEpuisees.class);
    }

    @Test
    void doitRefuserUnBrouillonEnNommantLeMotif() {
        // Arrange
        RegleDepistage regle = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));

        // Act
        VersionRegle refusee = regle.refuser(1, "  Seuil trop bas  ", modification(regle, APPROBATEUR));

        // Assert
        assertThat(refusee.statut()).isEqualTo(StatutVersion.REFUSEE);
        assertThat(refusee.motifRefus()).contains("Seuil trop bas");
        assertThat(regle.versionEnVigueurLe(AUJOURDHUI)).isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {" ", "TROP_LONG"})
    void doitRefuserUnRefusSansMotifOuAuMotifTropLong(String motif) {
        // Arrange
        RegleDepistage regle = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        String saisi = "TROP_LONG".equals(motif) ? "x".repeat(501) : motif;

        // Act & Assert
        assertThatThrownBy(() -> regle.refuser(1, saisi, modification(regle, APPROBATEUR)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp("motif", RegleDepistage.MOTIF_INVALIDE)));
    }

    @Test
    void doitRefuserDeDeciderUneVersionDejaDecidee() {
        // Arrange
        RegleDepistage regle = approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI));

        // Act & Assert
        assertThatThrownBy(() -> regle.refuser(1, "trop tard", modification(regle, APPROBATEUR)))
                .isInstanceOf(VersionNonBrouillon.class);
    }

    @Test
    void doitRefuserDeDeciderUneVersionInexistante() {
        // Arrange
        RegleDepistage regle = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));

        // Act & Assert
        assertThatThrownBy(() -> regle.approuver(9, AUJOURDHUI, modification(regle, APPROBATEUR)))
                .isInstanceOf(VersionIntrouvable.class);
    }

    @Test
    void doitRefuserUneApprobationPrepareeSurUneVersionDepassee() {
        // Arrange
        RegleDepistage regle = brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        Modification perimee = new Modification(new VersionAgregat(4), new Acteur("tiers"), MAINTENANT);

        // Act & Assert
        assertThatThrownBy(() -> regle.approuver(1, AUJOURDHUI, perimee)).isInstanceOf(ModificationConcurrente.class);
    }
}
