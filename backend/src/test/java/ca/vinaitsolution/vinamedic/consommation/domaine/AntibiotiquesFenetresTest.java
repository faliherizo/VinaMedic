package ca.vinaitsolution.vinamedic.consommation.domaine;

import ca.vinaitsolution.vinamedic.consommation.domaine.service.AntibiotiquesFenetres;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AntibiotiquesInfection;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FenetreInfection;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Jours;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MoleculeFenetre;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.SourcesCalcul;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.CONVERSIONS;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P2;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.dose;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.dosesDeP2;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.molecules;
import static org.assertj.core.api.Assertions.assertThat;

/** Antibiotiques reçus avant l'épisode infectieux et pendant son traitement (EF-26) ; cas P2 de la fiche VM-07 §9. */
class AntibiotiquesFenetresTest {

    private static final FenetreInfection EPISODE = new FenetreInfection(LocalDate.parse("2026-07-06"), 5, 3);

    @Test
    void doitRendreLesAntibiotiquesRecusAvantLEpisode() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(dosesDeP2(), molecules(), CONVERSIONS, List.of());

        // Act
        AntibiotiquesInfection antibiotiques = AntibiotiquesFenetres.autourDe(EPISODE, sources);

        // Assert
        assertThat(antibiotiques.fenetre()).isEqualTo(EPISODE);
        assertThat(antibiotiques.avant().jours()).isEqualTo(jours("2026-07-01", "2026-07-05"));
        assertThat(antibiotiques.avant().lot()).isEqualTo(1);
        assertThat(antibiotiques.avant().molecules()).containsExactly(new MoleculeFenetre("AMOX", 1, 2,
                Optional.of(new BigDecimal("2.00")), 0, jours("2026-07-03", "2026-07-03"), new TreeSet<>(List.of("PO"))));
    }

    @Test
    void doitRendreLesAntibiotiquesRecusPendantLeTraitement() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(dosesDeP2(), molecules(), CONVERSIONS, List.of());

        // Act
        AntibiotiquesInfection antibiotiques = AntibiotiquesFenetres.autourDe(EPISODE, sources);

        // Assert
        assertThat(antibiotiques.pendant().jours()).isEqualTo(jours("2026-07-06", "2026-07-08"));
        assertThat(antibiotiques.pendant().lot()).isEqualTo(3);
        assertThat(antibiotiques.pendant().molecules()).containsExactly(
                new MoleculeFenetre("AMOX", 2, 2, Optional.of(new BigDecimal("1.67")), 0, jours("2026-07-06", "2026-07-07"),
                        new TreeSet<>(List.of("PO"))),
                new MoleculeFenetre("FOSFO", 1, 1, Optional.empty(), 1, jours("2026-07-07", "2026-07-07"),
                        new TreeSet<>(List.of("IV"))),
                new MoleculeFenetre("PIP-TAZO", 1, 2, Optional.of(new BigDecimal("0.29")), 1, jours("2026-07-08", "2026-07-08"),
                        new TreeSet<>(List.of("IV"))));
    }

    @Test
    void doitRendreUneFenetreVideSansAdministration() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(dosesDeP2(), molecules(), CONVERSIONS, List.of());

        // Act
        AntibiotiquesInfection antibiotiques = AntibiotiquesFenetres.autourDe(new FenetreInfection(
                LocalDate.parse("2026-07-03"), 1, 1), sources);

        // Assert
        assertThat(antibiotiques.avant().lot()).isZero();
        assertThat(antibiotiques.avant().molecules()).isEmpty();
        assertThat(antibiotiques.pendant().molecules()).extracting(MoleculeFenetre::administrations).containsExactly(2L);
    }

    @Test
    void doitReunirLesVoiesEtLEtendueDUneMolecule() {
        // Arrange
        SourcesCalcul sources = new SourcesCalcul(List.of(dose(P2, "2026-07-08T08:00", "AMOX 3 G IV"),
                dose(P2, "2026-07-06T08:00", "AMOX 1.5 G PO"), dose(P2, "2026-07-07T08:00", "AMOX 100 ML PO")),
                molecules(), CONVERSIONS, List.of());

        // Act
        AntibiotiquesInfection antibiotiques = AntibiotiquesFenetres.autourDe(EPISODE, sources);

        // Assert
        assertThat(antibiotiques.pendant().molecules()).containsExactly(new MoleculeFenetre("AMOX", 3, 3,
                Optional.of(new BigDecimal("2.00")), 1, jours("2026-07-06", "2026-07-08"), new TreeSet<>(List.of("IV", "PO"))));
        assertThat(antibiotiques.pendant().lot()).isEqualTo(3);
    }

    private static Jours jours(String du, String au) {
        return new Jours(LocalDate.parse(du), LocalDate.parse(au));
    }
}
