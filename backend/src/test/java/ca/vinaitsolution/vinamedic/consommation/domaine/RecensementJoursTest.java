package ca.vinaitsolution.vinamedic.consommation.domaine;

import ca.vinaitsolution.vinamedic.consommation.domaine.service.RecensementJours;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Lieu;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Presence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.LIEU_A;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.LIEU_B;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P2;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.PERIODE;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.S1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.S2;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.presence;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.presences;
import static org.assertj.core.api.Assertions.assertThat;

/** Jours-présence par unité au recensement de fin de journée (convention ST-03 bis). */
class RecensementJoursTest {

    @Test
    void doitRecenserLesJoursDuJeuDeReference() {
        // Act
        Map<Lieu, Long> jours = RecensementJours.jours(presences(), PERIODE);

        // Assert
        assertThat(jours).containsExactlyInAnyOrderEntriesOf(Map.of(LIEU_A, 9L, LIEU_B, 13L));
    }

    @ParameterizedTest
    @CsvSource({"2026-06-29T10:00/2026-07-04T14:00, 3", "2026-07-03T23:59/2026-07-05T00:00, 2",
        "2026-07-03T00:00/2026-07-03T23:59, 0", "2026-07-05T20:00/2026-07-12T10:00, 6", "2026-07-02T08:00/, 9",
        "2026-06-01T08:00/2026-07-01T00:00, 0", "2026-06-01T08:00/2026-07-01T08:00, 0", "2026-06-01T08:00/2026-07-02T08:00, 1",
        "2026-07-10T23:00/, 1", "2026-07-11T00:00/, 0", "2026-07-01T00:00/2026-07-11T00:00, 10",
        "2026-07-01T00:00/2026-07-10T00:00, 9"})
    void doitCompterLeJourDAdmissionEtNonCeluiDeLaSortie(String intervalle, long attendu) {
        // Arrange
        List<Presence> presence = List.of(presence(S1, P1, LIEU_A,
                intervalle));

        // Act
        Map<Lieu, Long> jours = RecensementJours.jours(presence, PERIODE);

        // Assert
        assertThat(jours.getOrDefault(LIEU_A, 0L)).isEqualTo(attendu);
    }

    @Test
    void doitAdditionnerLesPresencesDUneMemeUnite() {
        // Arrange
        List<Presence> presences = List.of(
                presence(S1, P1, LIEU_A, "2026-07-01T08:00/2026-07-03T08:00"), presence(S2, P2, LIEU_A, "2026-07-09T08:00/"));

        // Act
        Map<Lieu, Long> jours = RecensementJours.jours(presences, PERIODE);

        // Assert
        assertThat(jours).containsExactlyEntriesOf(Map.of(LIEU_A, 4L));
    }

    @Test
    void doitOmettreUneUniteSansJourDansLaPeriode() {
        // Arrange
        List<Presence> presences = List.of(
                presence(S1, P1, LIEU_A, "2026-07-04T08:00/2026-07-04T20:00"));

        // Act
        Map<Lieu, Long> jours = RecensementJours.jours(presences, PERIODE);

        // Assert
        assertThat(jours).isEmpty();
    }
}
