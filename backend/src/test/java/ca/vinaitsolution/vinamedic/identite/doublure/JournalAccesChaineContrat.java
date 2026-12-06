package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.ChaineJournalAccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des ports {@link JournalAcces} et {@link ChaineJournalAccesLecture} (VM-21), joué contre la doublure et PostgreSQL. */
public interface JournalAccesChaineContrat {

    JournalAcces journal();

    ChaineJournalAccesLecture chaine();

    private Optional<TeteJournalAcces> tete(LocataireId locataire) {
        return chaine().parcourir(locataire, ChaineJournalAccesLecture.Instantane::tete);
    }

    private List<EntreeJournalAccesVue> tranche(LocataireId locataire, long apres, long jusqua) {
        return chaine().parcourir(locataire, instantane -> instantane.tranche(apres, jusqua));
    }

    private LocataireId journalDeDeux() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        journal().consigner(new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REFUSEE, Optional.empty(), Optional.empty(),
                Optional.empty(), ""));
        journal().consigner(new EvenementAcces(locataire, EvenementAcces.Nature.CONNEXION_REUSSIE, Optional.of(new SujetUtilisateur("jtremblay")),
                Optional.empty(), Optional.empty(), "détail"));
        return locataire;
    }

    @Test
    default void doitAvancerLaTeteSurLeDernierMaillon() {
        // Arrange
        LocataireId locataire = journalDeDeux();

        // Act
        TeteJournalAcces tete = tete(locataire).orElseThrow();

        // Assert
        assertThat(tete.rang()).isEqualTo(2);
        assertThat(tete.empreinte()).isEqualTo(tranche(locataire, 1, 2).getFirst().chainage().orElseThrow().empreinte());
    }

    @Test
    default void doitRelireUneTrancheParRangCroissant() {
        // Arrange
        LocataireId locataire = journalDeDeux();

        // Act
        List<EntreeJournalAccesVue> tranche = tranche(locataire, 0, 2);

        // Assert
        assertThat(tranche).extracting(entree -> entree.chainage().orElseThrow().rang()).containsExactly(1L, 2L);
        assertThat(tranche.getFirst().contenu()).isEqualTo(new EntreeJournalAccesVue.Contenu("CONNEXION_REFUSEE", "", "", "", ""));
        assertThat(tranche.getLast().horodatage()).isAfter(tranche.getFirst().horodatage());
    }

    @Test
    default void doitBornerLaTrancheAuxRangsDemandes() {
        // Arrange
        LocataireId locataire = journalDeDeux();

        // Act
        List<EntreeJournalAccesVue> tranche = tranche(locataire, 1, 1);

        // Assert
        assertThat(tranche).isEmpty();
    }

    @Test
    default void doitNeRendreAucuneTeteDUnAutreTenant() {
        // Arrange
        journalDeDeux();

        // Act
        Optional<TeteJournalAcces> tete = tete(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(tete).isEmpty();
    }

    @Test
    default void doitNeRendreAucunMaillonDUnAutreTenant() {
        // Arrange
        journalDeDeux();

        // Act
        List<EntreeJournalAccesVue> tranche = tranche(new LocataireId(UUID.randomUUID()), 0, Long.MAX_VALUE);

        // Assert
        assertThat(tranche).isEmpty();
    }
}
