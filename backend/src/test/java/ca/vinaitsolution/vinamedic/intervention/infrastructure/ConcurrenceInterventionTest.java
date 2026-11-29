package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.function.Supplier;

import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.ACCEPTEE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.MEDECIN;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.REFUSEE;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * CA-5 sous concurrence réelle (PostgreSQL) : deux suivis préparés sur la même version et écrits en même temps — l'un passe, l'autre
 * reçoit un conflit nommant l'auteur, et une seule entrée s'ajoute (l'écriture conditionnelle verrouille la ligne).
 */
class ConcurrenceInterventionTest extends IntegrationPostgres {

    @Autowired
    private InterventionRepository interventions;

    private static Supplier<Optional<Throwable>> ecrire(InterventionRepository depot, Intervention intervention, CyclicBarrier depart) {
        return () -> {
            attendre(depart);
            return Optional.ofNullable(catchThrowableDe(() -> depot.enregistrer(intervention)));
        };
    }

    private static Throwable catchThrowableDe(Runnable ecriture) {
        return org.assertj.core.api.Assertions.catchThrowable(ecriture::run);
    }

    private static void attendre(CyclicBarrier depart) {
        org.assertj.core.api.Assertions.assertThatNoException().isThrownBy(depart::await);
    }

    @Test
    void doitNeLaisserPasserQuUneDeDeuxEcrituresConcurrentes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Intervention consignee = InterventionFabrique.consignee(locataire);
        interventions.ajouter(consignee);
        Intervention premiere = interventions.parId(locataire, consignee.id()).orElseThrow();
        Intervention seconde = interventions.parId(locataire, consignee.id()).orElseThrow();
        premiere.suivre(InterventionFabrique.suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, InterventionFabrique.modification(premiere, MEDECIN));
        seconde.suivre(InterventionFabrique.suivi(AUJOURDHUI, REFUSEE), AUJOURDHUI,
                InterventionFabrique.modification(seconde, PHARMACIENNE));
        CyclicBarrier depart = new CyclicBarrier(2);

        // Act
        List<Optional<Throwable>> issues = List.of(CompletableFuture.supplyAsync(ecrire(interventions, premiere, depart)),
                CompletableFuture.supplyAsync(ecrire(interventions, seconde, depart))).stream().map(CompletableFuture::join).toList();

        // Assert
        assertThat(issues).filteredOn(Optional::isEmpty).hasSize(1);
        assertThat(issues).filteredOn(Optional::isPresent).singleElement()
                .satisfies(issue -> assertThat(issue.orElseThrow()).isInstanceOf(ModificationConcurrente.class));
        assertThat(interventions.parId(locataire, consignee.id()).orElseThrow().historique()).hasSize(2);
    }
}
