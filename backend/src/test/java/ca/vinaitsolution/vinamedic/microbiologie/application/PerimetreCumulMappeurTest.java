package ca.vinaitsolution.vinamedic.microbiologie.application;

import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.mappeur.PerimetreCumulMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.OptionsCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Périmètre rappelé par l'export (VM-14b) : lieux nommés par leur code et leur nom, un identifiant inconnu écrit tel quel. */
class PerimetreCumulMappeurTest {

    private static final UUID NORD = UUID.randomUUID();
    private static final UUID SEPT_NORD = UUID.randomUUID();
    private static final UUID FERMEE = UUID.randomUUID();

    @Test
    void doitNommerInstallationsEtUnitesEtGarderLIdentifiantDUneUniteInconnue() {
        // Arrange
        OptionsCumulVue options = new OptionsCumulVue(List.of(new InstallationVue(NORD, "HN", "Hôpital Nord", LocalDate.parse("2020-01-01"),
                Optional.empty(), true, Optional.empty())), List.of(new UniteVue(SEPT_NORD, NORD, "7N", "7e Nord")), List.of(), List.of(),
                List.of(), List.of());
        CriteresCumul criteres = new CriteresCumul(Optional.empty(), Optional.empty(), List.of(NORD), List.of(SEPT_NORD, FERMEE), List.of(),
                List.of(), List.of("CEFTRI"), List.of("J01D"));

        // Act
        PerimetreCumulVue perimetre = PerimetreCumulMappeur.perimetre(criteres, options);

        // Assert
        assertThat(perimetre.installations()).containsExactly(new PerimetreCumulVue.ValeurNommee("HN", Map.of("fr-CA", "Hôpital Nord")));
        assertThat(perimetre.unites()).containsExactly(new PerimetreCumulVue.ValeurNommee("7N", Map.of("fr-CA", "7e Nord")),
                new PerimetreCumulVue.ValeurNommee(FERMEE.toString(), Map.of()));
        assertThat(perimetre.antimicrobiens()).containsExactly("CEFTRI");
        assertThat(perimetre.classesAtc()).containsExactly("J01D");
    }
}
