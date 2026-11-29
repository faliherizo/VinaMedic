package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.ChirurgieEnregistree;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ChirurgieDejaAnnulee;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.FIN;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.INCISION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * VM-11 CA-6, CA-7 : saisie d'un cas chirurgical (type en vigueur, heures bornées, chaque erreur nommant son champ) ; annulation
 * motivée, unique, sur la version lue (ADR 0040) ; événement en types neutres.
 */
class ChirurgieTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final Acteur annuleur = new Acteur("annuleur");

    private Chirurgie saisir(String type, LocalDateTime incision, LocalDateTime fin) {
        return Chirurgie.saisir(new Chirurgie.Identite(new ChirurgieId(UUID.randomUUID()), locataire, patient),
                new Chirurgie.Faits(type, incision, fin, Chirurgie.SAISIE), new Chirurgie.Saisie(
                        new Signature(ProphylaxieFabrique.SAISISSEUR, MAINTENANT), AUJOURDHUI, List.of("ORTHO-PTH")));
    }

    private static List<String> champs(ValidationEchouee erreur) {
        return erreur.erreurs().stream().map(e -> e.champ() + "=" + e.code()).toList();
    }

    @Test
    void doitSaisirUnCasALaRevisionInitialeDeSonAuteur() {
        // Arrange
        LocalDateTime incision = INCISION;

        // Act
        Chirurgie chirurgie = saisir("ORTHO-PTH", incision, FIN);

        // Assert
        assertThat(chirurgie.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(chirurgie.revision().auteur()).contains(ProphylaxieFabrique.SAISISSEUR);
        assertThat(chirurgie.saisie().le()).isEqualTo(MAINTENANT);
        assertThat(chirurgie.annulation()).isEmpty();
        assertThat(chirurgie.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(chirurgie.acte()).isEqualTo(new ActeChirurgical(chirurgie.id(), "ORTHO-PTH", INCISION, FIN));
        assertThat(chirurgie.locataire()).isEqualTo(locataire);
        assertThat(chirurgie.faits().source()).isEqualTo(Chirurgie.SAISIE);
    }

    @Test
    void doitNommerLeTypeHorsCatalogueEtLesHeuresInvalides() {
        // Arrange
        LocalDateTime future = AUJOURDHUI.plusDays(1).atTime(8, 0);

        // Act & Assert
        assertThatThrownBy(() -> saisir("APPENDICE", future, future.minusHours(1)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(champs(erreur)).containsExactly(
                        "typeChirurgie=" + Chirurgie.TYPE_INVALIDE, "incisionLe=" + Chirurgie.INCISION_INVALIDE,
                        "finLe=" + Chirurgie.FIN_INVALIDE));
    }

    @Test
    void doitRefuserUnTypeMalFormeUneIncisionTropAncienneEtUneChirurgieTropLongue() {
        // Arrange
        LocalDateTime ancienne = AUJOURDHUI.minusDays(61).atTime(8, 0);

        // Act & Assert
        assertThatThrownBy(() -> saisir("type invalide", ancienne, ancienne.plusHours(25)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(champs(erreur)).containsExactly(
                        "typeChirurgie=" + Chirurgie.TYPE_INVALIDE, "incisionLe=" + Chirurgie.INCISION_INVALIDE,
                        "finLe=" + Chirurgie.FIN_INVALIDE));
    }

    @Test
    void doitRefuserUneFinApresAujourdhui() {
        // Arrange
        LocalDateTime incision = AUJOURDHUI.atTime(23, 0);

        // Act & Assert
        assertThatThrownBy(() -> saisir("ORTHO-PTH", incision, incision.plusHours(2)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(champs(erreur))
                        .containsExactly("finLe=" + Chirurgie.FIN_INVALIDE));
    }

    @Test
    void doitAnnulerUneFoisAvecSonMotifEtFaireSuccederLaRevision() {
        // Arrange
        Chirurgie chirurgie = saisir("ORTHO-PTH", INCISION, FIN);

        // Act
        chirurgie.annuler("  Saisie sur le mauvais usager ", new Modification(VersionAgregat.INITIALE, annuleur, MAINTENANT));

        // Assert
        assertThat(chirurgie.annulation()).hasValueSatisfying(annulation -> {
            assertThat(annulation.motif()).isEqualTo("Saisie sur le mauvais usager");
            assertThat(annulation.signature().par()).isEqualTo(annuleur);
        });
        assertThat(chirurgie.revision().version()).isEqualTo(VersionAgregat.INITIALE.suivante());
        assertThat(chirurgie.evenement(MAINTENANT).raison()).isEqualTo(ChirurgieEnregistree.ANNULEE);
    }

    @Test
    void doitRefuserUneSecondeAnnulation() {
        // Arrange
        Chirurgie chirurgie = saisir("ORTHO-PTH", INCISION, FIN);
        chirurgie.annuler("Erreur", new Modification(VersionAgregat.INITIALE, annuleur, MAINTENANT));
        Modification seconde = new Modification(chirurgie.revision().version(), annuleur, MAINTENANT);

        // Act & Assert
        assertThatThrownBy(() -> chirurgie.annuler("Encore", seconde)).isInstanceOf(ChirurgieDejaAnnulee.class);
    }

    @Test
    void doitRefuserUneAnnulationSurUneVersionDepassee() {
        // Arrange
        Chirurgie chirurgie = saisir("ORTHO-PTH", INCISION, FIN);
        Modification depassee = new Modification(new VersionAgregat(3), annuleur, MAINTENANT);

        // Act & Assert
        assertThatThrownBy(() -> chirurgie.annuler("Erreur", depassee)).isInstanceOf(ModificationConcurrente.class);
    }

    @ParameterizedTest(name = "« {0} »")
    @NullSource
    @ValueSource(strings = {" ", "501"})
    void doitExigerUnMotifDAnnulationDeUnACinqCentsCaracteres(String motif) {
        // Arrange
        Chirurgie chirurgie = saisir("ORTHO-PTH", INCISION, FIN);
        Modification modification = new Modification(VersionAgregat.INITIALE, annuleur, MAINTENANT);
        String saisi = "501".equals(motif) ? "x".repeat(501) : motif;

        // Act & Assert
        assertThatThrownBy(() -> chirurgie.annuler(saisi, modification)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitPublierLaSaisieEnTypesNeutres() {
        // Arrange
        Chirurgie chirurgie = saisir("ORTHO-PTH", INCISION, FIN);

        // Act
        ChirurgieEnregistree evenement = chirurgie.evenement(MAINTENANT);

        // Assert
        assertThat(evenement).isEqualTo(new ChirurgieEnregistree(locataire, chirurgie.id().valeur(), patient.valeur(),
                INCISION.toLocalDate(), ChirurgieEnregistree.SAISIE, MAINTENANT));
        assertThat(chirurgie.identite().patient()).isEqualTo(patient);
    }
}
