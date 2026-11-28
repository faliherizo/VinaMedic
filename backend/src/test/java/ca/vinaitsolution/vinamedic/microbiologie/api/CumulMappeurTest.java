package ca.vinaitsolution.vinamedic.microbiologie.api;

import ca.vinaitsolution.vinamedic.microbiologie.api.dto.OptionsCumulReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.ParametresCumulReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.ValeurOptionCumulReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.mappeur.CumulMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.OptionsCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ParametresCumulVue;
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

/** Vues des filtres et des paramètres de l'antibiogramme cumulé vers les réponses de l'API (VM-14). */
class CumulMappeurTest {

    private static final UUID INSTALLATION = UUID.randomUUID();
    private static final UUID UNITE = UUID.randomUUID();
    private static final ValeurCatalogueVue URINE = new ValeurCatalogueVue(UUID.randomUUID(), UUID.randomUUID(), "URINE",
            Map.of("fr-CA", "Urine"), 1, LocalDate.parse("2020-01-01"), Optional.empty(), true, false);

    @Test
    void doitProposerLesUnitesEtLesValeursDeCatalogue() {
        // Arrange
        OptionsCumulVue vue = new OptionsCumulVue(List.of(new InstallationVue(INSTALLATION, "HULL", "Hôpital de Hull",
                LocalDate.parse("2020-01-01"), Optional.empty(), true, Optional.empty())),
                List.of(new UniteVue(UNITE, INSTALLATION, "4E", "Médecine 4e")), List.of(URINE), List.of(), List.of(), List.of());

        // Act
        OptionsCumulReponse reponse = CumulMappeur.options(vue);

        // Assert
        assertThat(reponse.unites()).containsExactly(new OptionsCumulReponse.UniteOptionCumulReponse(UNITE, INSTALLATION,
                "Médecine 4e"));
        assertThat(reponse.typesSpecimen()).containsExactly(new ValeurOptionCumulReponse(URINE.id(), "URINE",
                Map.of("fr-CA", "Urine")));
    }

    @Test
    void doitRendreLesSpecimensProposesAuxParametres() {
        // Act
        ParametresCumulReponse reponse = CumulMappeur.parametres(new ParametresCumulVue(30, List.of(URINE.id()), 2, List.of(URINE)));

        // Assert
        assertThat(reponse.specimens()).extracting(ValeurOptionCumulReponse::code).containsExactly("URINE");
        assertThat(reponse.version()).isEqualTo(2);
    }
}
