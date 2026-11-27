package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Écritures concurrentes sur un même antimicrobien, sur PostgreSQL réel (ADR 0040, ADR 0041) : de deux ajouts partis de la même
 * version, l'un est enregistré, l'autre refusé par le verrou optimiste commun ({@link ModificationConcurrente}, 409) — rien ne se
 * perd en silence.
 */
class ConcurrencePharmacieTest extends IntegrationPostgres {

    private static final LocalDate FUTUR = LocalDate.parse("2099-01-01");
    private static final String AJOUTEE = "ajoutée";
    private static final String REFUSEE = "refusée";

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    /** Une écriture lancée en même temps que l'autre : son issue, ajoutée ou refusée (version dépassée). */
    private Callable<String> ecriture(CyclicBarrier depart, Runnable operation) {
        return () -> {
            depart.await(10, TimeUnit.SECONDS);
            try {
                operation.run();
                return AJOUTEE;
            } catch (ModificationConcurrente refus) {
                return REFUSEE;
            }
        };
    }

    private List<String> simultanement(Runnable premiere, Runnable seconde) throws Exception {
        CyclicBarrier depart = new CyclicBarrier(2);
        ExecutorService fils = Executors.newFixedThreadPool(2);
        try {
            List<Future<String>> issues = fils.invokeAll(List.of(ecriture(depart, premiere), ecriture(depart, seconde)));
            return List.of(issues.get(0).get(), issues.get(1).get());
        } finally {
            fils.shutdownNow();
        }
    }

    private Antimicrobien enregistre(String code) {
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), code);
        antimicrobiens.ajouter(antimicrobien);
        return antimicrobiens.parId(antimicrobien.locataire(), antimicrobien.id()).orElseThrow();
    }

    /** Fait succéder la révision de l'antimicrobien lu, comme un gestionnaire, et rend la version lue. */
    private static VersionAgregat reviser(Antimicrobien lu) {
        VersionAgregat versionLue = lu.revision().version();
        lu.decrire(lu.description(), AntimicrobienFabrique.modification(lu));
        return versionLue;
    }

    @Test
    void doitEnregistrerOuRefuserChaqueDddConcurrenteSansEnPerdre() throws Exception {
        // Arrange
        Antimicrobien lu = enregistre("CONC-DDD");
        DddReference iv = AntimicrobienFabrique.ddd("IV", "3", FUTUR);
        DddReference po = AntimicrobienFabrique.ddd("PO", "4", FUTUR);
        VersionAgregat versionLue = reviser(lu);

        // Act
        List<String> issues = simultanement(() -> antimicrobiens.ajouterDdd(lu, versionLue, iv),
                () -> antimicrobiens.ajouterDdd(lu, versionLue, po));

        // Assert
        List<DddReference> enregistrees = antimicrobiens.parId(lu.locataire(), lu.id()).orElseThrow().historique().ddd();
        assertThat(issues).containsExactlyInAnyOrder(AJOUTEE, REFUSEE);
        assertThat(enregistrees).hasSize(1);
    }

    @Test
    void doitNOuvrirQuUnePeriodeSousDeuxMisesSousSurveillanceConcurrentes() throws Exception {
        // Arrange
        Antimicrobien lu = enregistre("CONC-SURV");
        PeriodeSurveillance ouverte = PeriodeSurveillance.ouverteLe(FUTUR);
        VersionAgregat versionLue = reviser(lu);

        // Act
        List<String> issues = simultanement(() -> antimicrobiens.ouvrirSurveillance(lu, versionLue, ouverte),
                () -> antimicrobiens.ouvrirSurveillance(lu, versionLue, ouverte));

        // Assert
        assertThat(issues).containsExactlyInAnyOrder(AJOUTEE, REFUSEE);
        assertThat(antimicrobiens.parId(lu.locataire(), lu.id()).orElseThrow().historique().surveillances()).hasSize(1);
    }
}
