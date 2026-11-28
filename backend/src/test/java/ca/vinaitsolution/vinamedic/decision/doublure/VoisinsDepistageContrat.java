package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.application.vue.PrioriteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

/**
 * Contrat des voisins du dépistage (ADR 0048), exécuté contre les doublures et contre les adaptateurs des ports publiés sur
 * PostgreSQL réel (LSP) : échelle de priorité désignée, rangée dans l'ordre du catalogue ; contexte clinique de l'usager, borné à
 * lui seul.
 */
public interface VoisinsDepistageContrat {

    /** Jour de l'évaluation. */
    LocalDate aujourdhui();

    /** Échelle d'un tenant qui a désigné URGENTE (ordre 1, « Urgente » / « Urgent ») puis FAIBLE (ordre 2, « Faible »). */
    EchellePriorites echelleDesignee(LocataireId locataire);

    /** Échelle d'un tenant qui n'a rien désigné. */
    EchellePriorites echelleNonDesignee(LocataireId locataire);

    /** Contexte où l'usager a reçu, sous surveillance, un gramme de MERO (J01DH02) par voie IV chaque jour du jour {@code du}. */
    ContexteClinique meroQuotidien(LocataireId locataire, PatientRef patient, LocalDate du);

    @Test
    default void doitRangerLesPrioritesDeLEchelleDesigneeDansLOrdreDuCatalogue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        EchellePriorites echelle = echelleDesignee(locataire);

        // Act
        List<PrioriteVue> priorites = echelle.priorites(locataire);

        // Assert
        assertThat(priorites).containsExactly(new PrioriteVue("URGENTE", 1, Map.of("fr-CA", "Urgente", "en-CA", "Urgent")),
                new PrioriteVue("FAIBLE", 2, Map.of("fr-CA", "Faible")));
        assertThat(echelle.estDesignee(locataire)).isTrue();
    }

    @Test
    default void doitNeRienRendreSansEchelleDesignee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        EchellePriorites echelle = echelleNonDesignee(locataire);

        // Act
        List<PrioriteVue> priorites = echelle.priorites(locataire);

        // Assert
        assertThat(priorites).isEmpty();
        assertThat(echelle.estDesignee(locataire)).isFalse();
    }

    @Test
    default void doitRendreLesPrisesDeLUsagerAuJourDeLEvaluation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        ContexteClinique clinique = meroQuotidien(locataire, patient, aujourdhui().minusDays(2));

        // Act
        ContexteUsager contexte = clinique.contexte(locataire, patient, aujourdhui());

        // Assert
        assertThat(contexte.patient()).isEqualTo(patient);
        assertThat(contexte.jour()).isEqualTo(aujourdhui());
        assertThat(contexte.prises()).extracting(Prise::molecule, Prise::codeAtc, Prise::voie, Prise::jour, Prise::unite)
                .containsExactlyInAnyOrder(tuple("MERO", "J01DH02", "IV", aujourdhui().minusDays(2), "G"),
                        tuple("MERO", "J01DH02", "IV", aujourdhui().minusDays(1), "G"), tuple("MERO", "J01DH02", "IV", aujourdhui(), "G"));
        assertThat(contexte.prises()).allSatisfy(prise -> assertThat(prise.quantite()).isEqualByComparingTo(BigDecimal.ONE));
        assertThat(contexte.antibiogrammes()).isEmpty();
    }

    @Test
    default void doitNeRienRendreDUnAutreUsager() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ContexteClinique clinique = meroQuotidien(locataire, new PatientRef(UUID.randomUUID()), aujourdhui().minusDays(2));

        // Act
        ContexteUsager contexte = clinique.contexte(locataire, new PatientRef(UUID.randomUUID()), aujourdhui());

        // Assert
        assertThat(contexte.prises()).isEmpty();
    }
}
