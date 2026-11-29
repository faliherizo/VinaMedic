package ca.vinaitsolution.vinamedic.suivi.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.ListeTravailRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PorteeListe;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.entree;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.liste;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Bornes des listes sûres en concurrence (VM-09, CA-9, ADR 0053) contre PostgreSQL réel : deux ajouts simultanés à une liste qui
 * compte 499 entrées, ou deux créations simultanées dans un tenant qui compte 199 listes, n'en retiennent qu'un ; le comptage et
 * l'insertion se suivent sous verrou (ligne de la liste, verrou consultatif du tenant).
 */
class BornesListesConcurrenceTest extends IntegrationPostgres {

    @Autowired
    private ListeTravailRepository listes;

    @Autowired
    private EntreeListeRepository entrees;

    @Test
    void doitNeRetenirQuUnDeDeuxAjoutsSimultanesALaCinqCentiemeEntree() {
        // Arrange
        ListeTravail liste = liste(new LocataireId(UUID.randomUUID()), "Presque pleine", PorteeListe.personnelle());
        listes.ajouter(liste);
        IntStream.range(0, EntreeListe.MAXIMUM_PAR_LISTE - 1).forEach(rang -> entrees.ajouter(entree(liste, UUID.randomUUID(), true, null)));
        CyclicBarrier depart = new CyclicBarrier(2);

        // Act
        List<Boolean> issues = simultanement(depart, () -> entrees.ajouter(entree(liste, UUID.randomUUID(), false, null)));

        // Assert
        assertThat(issues).containsExactlyInAnyOrder(true, false);
        assertThat(entrees.nombre(liste.locataire(), liste.id())).isEqualTo(EntreeListe.MAXIMUM_PAR_LISTE);
    }

    @Test
    void doitNeRetenirQuUneDeDeuxCreationsSimultaneesALaDeuxCentiemeListe() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        IntStream.range(0, ListeTravail.MAXIMUM_PAR_TENANT - 1).forEach(rang -> listes.ajouter(liste(locataire, "L" + rang,
                PorteeListe.personnelle())));
        CyclicBarrier depart = new CyclicBarrier(2);

        // Act
        List<Boolean> issues = simultanement(depart, () -> listes.ajouter(liste(locataire, "Concurrente " + UUID.randomUUID(),
                PorteeListe.personnelle())));

        // Assert
        assertThat(issues).containsExactlyInAnyOrder(true, false);
        assertThat(listes.nombre(locataire)).isEqualTo(ListeTravail.MAXIMUM_PAR_TENANT);
    }

    /** Lance deux fois l'écriture en même temps ; vrai si elle a réussi, faux si elle a été refusée. */
    private static List<Boolean> simultanement(CyclicBarrier depart, Runnable ecriture) {
        Supplier<Boolean> tentative = () -> {
            attendre(depart);
            return reussir(ecriture);
        };
        CompletableFuture<Boolean> premiere = CompletableFuture.supplyAsync(tentative);
        CompletableFuture<Boolean> seconde = CompletableFuture.supplyAsync(tentative);
        return List.of(premiere.join(), seconde.join());
    }

    private static boolean reussir(Runnable ecriture) {
        try {
            ecriture.run();
            return true;
        } catch (RuntimeException refus) {
            return false;
        }
    }

    private static void attendre(CyclicBarrier depart) {
        try {
            depart.await();
        } catch (Exception interruption) {
            throw new IllegalStateException(interruption);
        }
    }
}
