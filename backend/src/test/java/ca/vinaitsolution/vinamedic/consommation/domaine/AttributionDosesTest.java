package ca.vinaitsolution.vinamedic.consommation.domaine;

import ca.vinaitsolution.vinamedic.consommation.domaine.service.AttributionDoses;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Lieu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.LIEU_A;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.LIEU_B;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P4;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.S1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.S2;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.dose;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.doseDuSejour;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.presences;
import static org.assertj.core.api.Assertions.assertThat;

/** Attribution d'une dose à l'unité du mouvement en cours à l'instant de l'administration (CA-5). */
class AttributionDosesTest {

    private final AttributionDoses attribution = new AttributionDoses(presences());

    @ParameterizedTest
    @CsvSource({"2026-07-04T09:00, 0a", "2026-07-04T13:59, 0a", "2026-07-04T14:00, 0b", "2026-07-08T10:59, 0b",
        "2026-06-29T10:00, 0a"})
    void doitAttribuerLaDoseAuMouvementEnCoursASonInstant(String instant, String unite) {
        // Act
        Optional<Lieu> lieu = attribution.lieuDe(dose(P1, instant, "VANCO 1 G IV"));

        // Assert
        assertThat(lieu).contains(new Lieu(JeuReferenceDomaine.H1, JeuReferenceDomaine.uuid(unite)));
    }

    @ParameterizedTest
    @CsvSource({"2026-06-29T09:59", "2026-07-08T11:00"})
    void doitTenirPourHorsSejourUneDoseAvantLAdmissionOuDesLaSortie(String instant) {
        // Act
        Optional<Lieu> lieu = attribution.lieuDe(dose(P1, instant, "VANCO 1 G IV"));

        // Assert
        assertThat(lieu).isEmpty();
    }

    @Test
    void doitTenirPourHorsSejourLaDoseDUnUsagerSansMouvement() {
        // Act
        Optional<Lieu> lieu = attribution.lieuDe(dose(P4, "2026-07-03T12:00", "CEFTRI 1 G IV"));

        // Assert
        assertThat(lieu).isEmpty();
    }

    @Test
    void doitChercherLaDoseDansLeSejourTransmis() {
        // Act
        Optional<Lieu> lieu = attribution.lieuDe(doseDuSejour(P1, S1, "2026-07-05T09:00", "VANCO 1 G IV"));

        // Assert
        assertThat(lieu).contains(LIEU_B);
    }

    @Test
    void doitTenirPourHorsSejourUneDoseDontLeSejourTransmisNeLaCouvrePas() {
        // Act
        Optional<Lieu> lieu = attribution.lieuDe(doseDuSejour(P1, S2, "2026-07-01T08:00", "VANCO 1 G IV"));

        // Assert
        assertThat(lieu).isEmpty();
    }

    @Test
    void doitAttribuerUneDoseSansSejourTransmisAuSejourQuiLaCouvre() {
        // Act
        Optional<Lieu> lieu = attribution.lieuDe(dose(P1, "2026-07-01T08:00", "VANCO 1 G IV"));

        // Assert
        assertThat(lieu).contains(LIEU_A);
    }
}
