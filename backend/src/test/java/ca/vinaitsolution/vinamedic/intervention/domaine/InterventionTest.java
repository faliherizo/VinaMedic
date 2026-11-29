package ca.vinaitsolution.vinamedic.intervention.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.InterventionJournalisee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.HistoriqueComplet;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Correction;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EntreeHistorique;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NatureEntree;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Texte;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.ACCEPTEE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.ARRET;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.DESESCALADE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.MEDECIN;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.RECOMMANDATION;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.REFUSEE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.consignee;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.modification;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.suivi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** EF-13 : intervention typée, résultat, suivi daté, historique en ajout seul dont l'état courant est la projection (ADR 0052). */
class InterventionTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    private static Correction correction(Optional<Texte> recommandation) {
        return new Correction(Texte.motif("Erreur de saisie"), Optional.empty(), Optional.empty(), recommandation);
    }

    @Test
    void doitConsignerUneInterventionEnAttenteDeReponse() {
        // Act
        Intervention intervention = consignee(LOCATAIRE);

        // Assert
        assertThat(intervention.type()).isEqualTo(DESESCALADE);
        assertThat(intervention.resultat()).isEmpty();
        assertThat(intervention.recommandation()).isEqualTo(RECOMMANDATION);
        assertThat(intervention.du()).isEqualTo(AUJOURDHUI);
        assertThat(intervention.dernierSuiviDu()).isEmpty();
        assertThat(intervention.revision()).isEqualTo(Revision.initiale(PHARMACIENNE, MAINTENANT));
        assertThat(intervention.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(intervention.entreesNouvelles()).singleElement().satisfies(entree -> {
            assertThat(entree.rang()).isEqualTo(1);
            assertThat(entree.nature()).isEqualTo(NatureEntree.CONSIGNATION);
            assertThat(entree.ecriture().par()).isEqualTo(PHARMACIENNE);
        });
    }

    @Test
    void doitRendreCourantLeResultatDuDernierSuiviDate() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);
        intervention.suivre(suivi(AUJOURDHUI, REFUSEE), AUJOURDHUI, modification(intervention, MEDECIN));

        // Act
        intervention.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(intervention, MEDECIN));

        // Assert
        assertThat(intervention.resultat()).contains(ACCEPTEE);
        assertThat(intervention.dernierSuiviDu()).contains(AUJOURDHUI);
        assertThat(intervention.recommandation()).isEqualTo(RECOMMANDATION);
        assertThat(intervention.historique()).extracting(EntreeHistorique::rang).containsExactly(1, 2, 3);
        assertThat(intervention.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(intervention.revision().auteur()).contains(MEDECIN);
    }

    @Test
    void doitRefuserUnSuiviAnterieurAuJourDeLIntervention() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);

        // Act & Assert
        assertThatThrownBy(() -> intervention.suivre(suivi(AUJOURDHUI.minusDays(1), ACCEPTEE), AUJOURDHUI,
                modification(intervention, MEDECIN))).isInstanceOf(ValidationEchouee.class).hasMessage(ValidationEchouee.CODE)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().champ()).isEqualTo("date");
    }

    @Test
    void doitRefuserUnSuiviDateDApresAujourdhui() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);

        // Act & Assert
        assertThatThrownBy(() -> intervention.suivre(suivi(AUJOURDHUI.plusDays(1), ACCEPTEE), AUJOURDHUI,
                modification(intervention, MEDECIN))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitCorrigerParUneEntreeMotiveeSansEffacerLEntreeCorrigee() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);
        Correction correction = new Correction(Texte.motif("Type mal choisi"), Optional.of(ARRET), Optional.of(REFUSEE),
                Optional.of(new Texte("Cesser l'antibiotique")));

        // Act
        intervention.corriger(correction, AUJOURDHUI, modification(intervention, PHARMACIENNE));

        // Assert
        assertThat(intervention.type()).isEqualTo(ARRET);
        assertThat(intervention.resultat()).contains(REFUSEE);
        assertThat(intervention.recommandation()).isEqualTo(new Texte("Cesser l'antibiotique"));
        assertThat(intervention.historique()).hasSize(2);
        assertThat(intervention.consignation().valeurs().type()).contains(DESESCALADE);
        assertThat(intervention.historique().getLast().motif()).contains(Texte.motif("Type mal choisi"));
        assertThat(intervention.historique().getLast().nature()).isEqualTo(NatureEntree.CORRECTION);
    }

    @Test
    void doitNePoserQueLesValeursQuiChangent() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);
        Correction correction = new Correction(Texte.motif("Résultat ajouté"), Optional.of(DESESCALADE), Optional.of(ACCEPTEE),
                Optional.of(RECOMMANDATION));

        // Act
        intervention.corriger(correction, AUJOURDHUI, modification(intervention, PHARMACIENNE));

        // Assert
        EntreeHistorique.Valeurs valeurs = intervention.historique().getLast().valeurs();
        assertThat(valeurs.type()).isEmpty();
        assertThat(valeurs.texte()).isEmpty();
        assertThat(valeurs.resultat()).contains(ACCEPTEE);
    }

    @Test
    void doitRefuserUneCorrectionQuiNeChangeRien() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);
        Correction correction = new Correction(Texte.motif("Rien"), Optional.of(DESESCALADE), Optional.empty(),
                Optional.of(RECOMMANDATION));

        // Act & Assert
        assertThatThrownBy(() -> intervention.corriger(correction, AUJOURDHUI, modification(intervention, PHARMACIENNE)))
                .isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().code())
                .isEqualTo(Intervention.CORRECTION_SANS_EFFET);
    }

    @Test
    void doitRefuserUneCorrectionDuMemeResultat() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);
        intervention.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(intervention, MEDECIN));
        Correction correction = new Correction(Texte.motif("Rien"), Optional.empty(), Optional.of(ACCEPTEE), Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> intervention.corriger(correction, AUJOURDHUI, modification(intervention, PHARMACIENNE)))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneEcriturePrepareeSurUneVersionDepassee() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);
        Modification perimee = modification(intervention, MEDECIN);
        intervention.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(intervention, PHARMACIENNE));

        // Act & Assert
        assertThatThrownBy(() -> intervention.corriger(correction(Optional.of(new Texte("Autre"))), AUJOURDHUI, perimee))
                .isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitRefuserLaCentUniemeEntree() {
        // Arrange
        Intervention pleine = new Intervention(consignee(LOCATAIRE).identite(), IntStream.rangeClosed(1, 100)
                .mapToObj(rang -> new EntreeHistorique(rang, rang == 1 ? NatureEntree.CONSIGNATION : NatureEntree.SUIVI, AUJOURDHUI,
                        new EntreeHistorique.Ecriture(MAINTENANT, PHARMACIENNE), new EntreeHistorique.Valeurs(
                        Optional.of(DESESCALADE), Optional.empty(), Optional.of(RECOMMANDATION)), Optional.empty())).toList(),
                new Revision(new VersionAgregat(99), Optional.of(PHARMACIENNE), MAINTENANT));

        // Act & Assert
        assertThatThrownBy(() -> pleine.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(pleine, MEDECIN)))
                .isInstanceOf(HistoriqueComplet.class).hasMessage(HistoriqueComplet.CODE);
    }

    @Test
    void doitReconstituerSansEntreeNouvelleEtNAjouterQueLaSuivante() {
        // Arrange
        Intervention enregistree = consignee(LOCATAIRE);
        Intervention relue = new Intervention(enregistree.identite(), enregistree.historique(), enregistree.revision());

        // Act
        relue.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(relue, MEDECIN));

        // Assert
        assertThat(relue.entreesNouvelles()).extracting(EntreeHistorique::rang).containsExactly(2);
        assertThat(relue.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(relue.evenements()).singleElement().isEqualTo(new InterventionJournalisee(LOCATAIRE, MEDECIN,
                relue.id().valeur(), relue.identite().patient().valeur(), "SUIVI"));
    }

    @Test
    void doitRefuserUnHistoriqueSansConsignationEnTete() {
        // Arrange
        Intervention consignee = consignee(LOCATAIRE);
        List<EntreeHistorique> suivis = List.of(new EntreeHistorique(1, NatureEntree.SUIVI, AUJOURDHUI,
                new EntreeHistorique.Ecriture(MAINTENANT, PHARMACIENNE), new EntreeHistorique.Valeurs(Optional.empty(),
                Optional.empty(), Optional.of(RECOMMANDATION)), Optional.empty()));

        // Act & Assert
        assertThatThrownBy(() -> new Intervention(consignee.identite(), suivis, consignee.revision()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUnHistoriqueVide() {
        // Arrange
        Intervention consignee = consignee(LOCATAIRE);

        // Act & Assert
        assertThatThrownBy(() -> new Intervention(consignee.identite(), Collections.emptyList(), consignee.revision()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitPublierUnEvenementNeutreParEntreeNouvelle() {
        // Arrange
        Intervention intervention = consignee(LOCATAIRE);

        // Act
        List<InterventionJournalisee> evenements = intervention.evenements();

        // Assert
        assertThat(evenements).singleElement().satisfies(evenement -> {
            assertThat(evenement.locataire()).isEqualTo(LOCATAIRE);
            assertThat(evenement.nature()).isEqualTo("CONSIGNATION");
            assertThat(evenement.acteur()).isEqualTo(PHARMACIENNE);
        });
    }
}
