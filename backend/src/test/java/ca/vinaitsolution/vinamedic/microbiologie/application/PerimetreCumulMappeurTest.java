package ca.vinaitsolution.vinamedic.microbiologie.application;

import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.mappeur.PerimetreCumulMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.OptionsCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Périmètre rappelé par l'export (VM-14b) : lieux nommés par leur code et leur nom, spécimens et organismes par leurs libellés, un
 * identifiant inconnu écrit tel quel.
 */
class PerimetreCumulMappeurTest {

    private static final UUID NORD = UUID.randomUUID();
    private static final UUID SEPT_NORD = UUID.randomUUID();
    private static final UUID FERMEE = UUID.randomUUID();
    private static final UUID HEMOCULTURE = UUID.randomUUID();
    private static final UUID SARM = UUID.randomUUID();

    private static ValeurCatalogueVue valeur(UUID id, String code, String libelle) {
        return new ValeurCatalogueVue(id, UUID.randomUUID(), code, Map.of("fr-CA", libelle), 1, LocalDate.parse("2020-01-01"),
                Optional.empty(), true, false);
    }

    @Test
    void doitNommerInstallationsEtUnitesEtGarderLIdentifiantDUneUniteInconnue() {
        // Arrange
        OptionsCumulVue options = new OptionsCumulVue(List.of(new InstallationVue(NORD, "HN", "Hôpital Nord", LocalDate.parse("2020-01-01"),
                Optional.empty(), true, Optional.empty())), List.of(new UniteVue(SEPT_NORD, NORD, "7N", "7e Nord")),
                List.of(valeur(HEMOCULTURE, "HEMOC", "Hémoculture")), List.of(valeur(SARM, "SARM", "SARM")), List.of(), List.of());
        CriteresCumul criteres = new CriteresCumul(Optional.empty(), Optional.empty(), List.of(NORD), List.of(SEPT_NORD, FERMEE),
                List.of(HEMOCULTURE), List.of(SARM), List.of("CEFTRI"), List.of("J01D"));

        // Act
        PerimetreCumulVue perimetre = PerimetreCumulMappeur.perimetre(criteres, options);

        // Assert
        assertThat(perimetre.installations()).containsExactly(new PerimetreCumulVue.ValeurNommee("HN", Map.of("fr-CA", "Hôpital Nord")));
        assertThat(perimetre.unites()).containsExactly(new PerimetreCumulVue.ValeurNommee("7N", Map.of("fr-CA", "7e Nord")),
                new PerimetreCumulVue.ValeurNommee(FERMEE.toString(), Map.of()));
        assertThat(perimetre.typesSpecimen()).containsExactly(new PerimetreCumulVue.ValeurNommee("HEMOC", Map.of("fr-CA", "Hémoculture")));
        assertThat(perimetre.organismes()).containsExactly(new PerimetreCumulVue.ValeurNommee("SARM", Map.of("fr-CA", "SARM")));
        assertThat(perimetre.antimicrobiens()).containsExactly("CEFTRI");
        assertThat(perimetre.classesAtc()).containsExactly("J01D");
    }
}
