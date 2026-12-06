package ca.vinaitsolution.vinamedic.parcours.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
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
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Présences par unité (VM-14, VM-07) sur PostgreSQL réel, RLS comprise : intervalles des mouvements effectifs, bornés à la période. */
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
    private final UUID patient = UUID.randomUUID();
    private final UUID installation = UUID.randomUUID();
    private Sejour sejour;

    @BeforeEach
    void admettreTransfererSortir() {
        sejour = Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(new PatientRef(patient),
                new InstallationRef(installation), new NumeroVisite("V-" + UUID.randomUUID().toString().substring(0, 8))),
                new Mouvement(uniteA, MATIN, NatureMouvement.ADMISSION));
        sejours.ajouter(sejour);
        sejour.transferer(uniteB, MATIN.plusDays(2));
        sejour.sortir(MATIN.plusDays(5));
        sejours.mettreAJour(sejour);
    }

    @Test
    void doitRendreLIntervalleDePresenceDansChaqueUniteDemandee() {
        // Act
        LotPresencesVue lues = presences.presences(locataire, PresencesUnites.Perimetre.unites(Set.of(uniteA.valeur().toString(),
                uniteB.valeur().toString())), MARS, 10);

        // Assert
        assertThat(lues.depasse()).isFalse();
        assertThat(lues.elements()).containsExactlyInAnyOrder(presence(uniteA, MATIN, MATIN.plusDays(2)),
                presence(uniteB, MATIN.plusDays(2), MATIN.plusDays(5)));
    }

    @Test
    void doitTaireLesPresencesDUnSejourDontLAdmissionEstAnnulee() {
        // Arrange
        Sejour annule = Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(new PatientRef(UUID.randomUUID()),
                new InstallationRef(installation), new NumeroVisite("V-" + UUID.randomUUID().toString().substring(0, 8))),
                new Mouvement(uniteA, MATIN.plusDays(1), NatureMouvement.ADMISSION));
        sejours.ajouter(annule);
        annule.annuler(NatureMouvement.ADMISSION, MATIN.plusDays(1).plusHours(1));
        sejours.mettreAJour(annule);

        // Act
        LotPresencesVue lues = presences.presences(locataire, PresencesUnites.Perimetre.unites(Set.of(uniteA.valeur().toString())), MARS, 10);

        // Assert
        assertThat(lues.elements()).containsExactly(presence(uniteA, MATIN, MATIN.plusDays(2)));
    }

    @Test
    void doitBornerLaPresenceALaPeriode() {
        // Arrange
        PresencesUnites.Periode journee = new PresencesUnites.Periode(MATIN.plusDays(1), MATIN.plusDays(1).plusHours(12));

        // Act
        LotPresencesVue lues = presences.presences(locataire, PresencesUnites.Perimetre.unites(Set.of(uniteA.valeur().toString())),
                journee, 10);

        // Assert
        assertThat(lues.elements()).containsExactly(presence(uniteA, MATIN.plusDays(1), MATIN.plusDays(1).plusHours(12)));
    }

    @Test
    void doitSignalerLeDepassementDeLaLimiteSansRendrePlusQueLaLimite() {
        // Act
        LotPresencesVue lues = presences.presences(locataire, PresencesUnites.Perimetre.unites(Set.of(uniteA.valeur().toString(),
                uniteB.valeur().toString())), MARS, 1);

        // Assert
        assertThat(lues.depasse()).isTrue();
        assertThat(lues.elements()).hasSize(1);
    }

    @Test
    void doitTenirUnIdentifiantMalFormePourAucuneUnite() {
        // Act
        LotPresencesVue lues = presences.presences(locataire, PresencesUnites.Perimetre.unites(Set.of("pas-un-uuid")), MARS, 10);

        // Assert
        assertThat(lues.elements()).isEmpty();
        assertThat(lues.depasse()).isFalse();
    }

    @Test
    void doitCloisonnerLesPresencesParTenant() {
        // Act
        LotPresencesVue lues = presences.presences(new LocataireId(UUID.randomUUID()), PresencesUnites.Perimetre.toutes(), MARS, 10);

        // Assert
        assertThat(lues.elements()).isEmpty();
    }

    @Test
    void doitRendreLesPresencesDeToutesLesUnitesDuTenant() {
        // Act
        LotPresencesVue lues = presences.presences(locataire, PresencesUnites.Perimetre.toutes(), MARS, 10);

        // Assert
        assertThat(lues.elements()).containsExactly(presence(uniteA, MATIN, MATIN.plusDays(2)),
                presence(uniteB, MATIN.plusDays(2), MATIN.plusDays(5)));
    }

    private PresenceUniteVue presence(UniteRef unite, LocalDateTime debut, LocalDateTime fin) {
        return new PresenceUniteVue(sejour.id().valeur(), patient, installation, unite.valeur(), debut, fin);
    }
}
