package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port publié {@link ReferentielAntimicrobiens} (VM-01, CA-7), exécuté sur la doublure et sur PostgreSQL réel : ce
 * que {@code consommation} et {@code decision} pourront tenir pour acquis.
 */
public interface ReferentielAntimicrobiensContrat {

    AntimicrobienRepository antimicrobiens();

    ReferentielAntimicrobiens referentiel();

    private Antimicrobien enregistre(LocataireId locataire, String code) {
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(locataire, code);
        antimicrobiens().ajouter(antimicrobien);
        return antimicrobien;
    }

    @Test
    default void doitPublierLAntimicrobienDUnCodeDansSonTenantSeulement() {
        // Arrange
        Antimicrobien antimicrobien = enregistre(new LocataireId(UUID.randomUUID()), "PIP-TAZO");

        // Act
        Optional<AntimicrobienPublieVue> publie = referentiel().parCode(antimicrobien.locataire(), "PIP-TAZO");

        // Assert
        assertThat(publie).contains(new AntimicrobienPublieVue(antimicrobien.id().valeur(), "PIP-TAZO",
                Map.of("fr-CA", "Pipéracilline-tazobactam", "en-CA", "Piperacillin-tazobactam"), "PIP-TAZO", "J01CR05", "J01CR"));
        assertThat(referentiel().parCode(new LocataireId(UUID.randomUUID()), "PIP-TAZO")).isEmpty();
    }

    @ParameterizedTest(name = "« {0} » : inconnu")
    @NullSource
    @ValueSource(strings = {"code invalide", "INCONNU"})
    default void doitTenirPourInconnuUnCodeMalFormeOuAbsent(String code) {
        // Arrange
        Antimicrobien antimicrobien = enregistre(new LocataireId(UUID.randomUUID()), "PIP-TAZO");

        // Act
        Optional<AntimicrobienPublieVue> publie = referentiel().parCode(antimicrobien.locataire(), code);

        // Assert
        assertThat(publie).isEmpty();
    }

    @ParameterizedTest(name = "DDD IV le {0} : {1} g")
    @CsvSource({"2089-01-01,14", "2095-12-31,14", "2096-01-01,12.5", "2100-06-30,12.5"})
    default void doitRendreLaDddDeLaVoieEnVigueurALaDate(LocalDate jour, BigDecimal quantite) {
        // Arrange
        Antimicrobien antimicrobien = enregistre(new LocataireId(UUID.randomUUID()), "AMOX");

        // Act
        Optional<DddVue> ddd = referentiel().dddEnVigueur(antimicrobien.locataire(), "AMOX", "IV", jour);

        // Assert
        assertThat(ddd).get().extracting(DddVue::quantite).isEqualTo(quantite);
    }

    @ParameterizedTest(name = "« {0} », voie « {1} » le {2} : aucune DDD")
    @CsvSource({"AMOX,IV,2088-12-31", "AMOX,SC,2096-06-30", "INCONNU,IV,2096-06-30", "amox minuscule,IV,2096-06-30",
            "AMOX,voie invalide,2096-06-30"})
    default void doitNeRendreAucuneDddSansValeurEnVigueur(String code, String voie, LocalDate jour) {
        // Arrange
        Antimicrobien antimicrobien = enregistre(new LocataireId(UUID.randomUUID()), "AMOX");

        // Act
        Optional<DddVue> ddd = referentiel().dddEnVigueur(antimicrobien.locataire(), code, voie, jour);

        // Assert
        assertThat(ddd).isEmpty();
    }

    @ParameterizedTest(name = "{0} le {1} : sous surveillance = {2}")
    @CsvSource({"VANCO,2093-12-31,false", "VANCO,2094-01-01,true", "VANCO,2094-12-31,true", "VANCO,2095-01-01,false",
            "VANCO,2096-03-01,true", "INCONNU,2096-03-01,false", "code invalide,2096-03-01,false"})
    default void doitDireSiLaMoleculeEstSousSurveillanceALaDate(String code, LocalDate jour, boolean attendu) {
        // Arrange
        Antimicrobien antimicrobien = enregistre(new LocataireId(UUID.randomUUID()), "VANCO");

        // Act
        boolean surveillee = referentiel().estSousSurveillance(antimicrobien.locataire(), code, jour);

        // Assert
        assertThat(surveillee).isEqualTo(attendu);
    }
}
