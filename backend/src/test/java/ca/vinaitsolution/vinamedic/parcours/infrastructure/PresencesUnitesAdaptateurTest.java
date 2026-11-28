package ca.vinaitsolution.vinamedic.parcours.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Présences par unité (VM-14) sur PostgreSQL réel, RLS comprise : intervalles des mouvements effectifs, bornés à la période. */
class PresencesUnitesAdaptateurTest extends IntegrationPostgres {

    private static final LocalDateTime MATIN = LocalDateTime.parse("2026-03-02T08:00");
    private static final PresencesUnites.Periode MARS = new PresencesUnites.Periode(LocalDateTime.parse("2026-03-01T00:00"),
            LocalDateTime.parse("2026-04-01T00:00"));

    @Autowired
    private SejourRepository sejours;

    @Autowired
    private PresencesUnites presences;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UniteRef uniteA = new UniteRef(UUID.randomUUID());
    private final UniteRef uniteB = new UniteRef(UUID.randomUUID());
    private Sejour sejour;

    @BeforeEach
    void admettreTransfererSortir() {
        sejour = Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(new PatientRef(UUID.randomUUID()),
                new InstallationRef(UUID.randomUUID()), new NumeroVisite("V-" + UUID.randomUUID().toString().substring(0, 8))),
                new Mouvement(uniteA, MATIN, NatureMouvement.ADMISSION));
        sejours.ajouter(sejour);
        sejour.transferer(uniteB, MATIN.plusDays(2));
        sejour.sortir(MATIN.plusDays(5));
        sejours.mettreAJour(sejour);
    }

    @Test
    void doitRendreLIntervalleDePresenceDansChaqueUniteDemandee() {
        // Act
        List<PresenceUniteVue> lues = presences.presences(locataire, Set.of(uniteA.valeur().toString(),
                uniteB.valeur().toString()), MARS, 10);

        // Assert
        assertThat(lues).containsExactlyInAnyOrder(
                new PresenceUniteVue(sejour.id().valeur(), uniteA.valeur(), MATIN, MATIN.plusDays(2)),
                new PresenceUniteVue(sejour.id().valeur(), uniteB.valeur(), MATIN.plusDays(2), MATIN.plusDays(5)));
    }

    @Test
    void doitBornerLaPresenceALaPeriode() {
        // Arrange
        PresencesUnites.Periode journee = new PresencesUnites.Periode(MATIN.plusDays(1), MATIN.plusDays(1).plusHours(12));

        // Act
        List<PresenceUniteVue> lues = presences.presences(locataire, Set.of(uniteA.valeur().toString()), journee, 10);

        // Assert
        assertThat(lues).containsExactly(new PresenceUniteVue(sejour.id().valeur(), uniteA.valeur(), MATIN.plusDays(1),
                MATIN.plusDays(1).plusHours(12)));
    }

    @Test
    void doitLireUneLigneDePlusQueLaLimite() {
        // Act
        List<PresenceUniteVue> lues = presences.presences(locataire, Set.of(uniteA.valeur().toString(),
                uniteB.valeur().toString()), MARS, 1);

        // Assert
        assertThat(lues).hasSize(2);
    }

    @Test
    void doitTenirUnIdentifiantMalFormePourAucuneUnite() {
        // Act
        List<PresenceUniteVue> lues = presences.presences(locataire, Set.of("pas-un-uuid"), MARS, 10);

        // Assert
        assertThat(lues).isEmpty();
    }

    @Test
    void doitCloisonnerLesPresencesParTenant() {
        // Act
        List<PresenceUniteVue> lues = presences.presences(new LocataireId(UUID.randomUUID()), Set.of(uniteA.valeur().toString()),
                MARS, 10);

        // Assert
        assertThat(lues).isEmpty();
    }
}
