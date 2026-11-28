package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.entite.ConversionUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionDejaDefinie;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ConversionUniteId;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat des conversions d'unités (LSP), exécuté contre la doublure et contre les adaptateurs JPA sur PostgreSQL réel. */
public interface ConversionUnitesContrat {

    ConversionUniteRepository conversions();

    ConversionUniteLecture lecture();

    static ConversionUnite conversion(LocataireId locataire, String source, String cible, String facteur) {
        return new ConversionUnite(new ConversionUniteId(UUID.randomUUID()), locataire, new ConversionUnite.Definition(
                new CodeUnite(source), new CodeUnite(cible), new FacteurConversion(new BigDecimal(facteur))),
                Instant.parse("2026-11-01T12:00:00Z"));
    }

    @Test
    default void doitRelireLaConversionDansSaTable() {
        // Arrange
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        conversions().ajouter(conversion(tenant, "MG", "G", "0.001"));

        // Act
        TableConversions table = lecture().table(tenant);

        // Assert
        assertThat(table.convertir(new BigDecimal("1000"), "MG", "G")).hasValueSatisfying(quantite ->
                assertThat(quantite).isEqualByComparingTo("1"));
    }

    @Test
    default void doitTrouverLaPaireDansLesDeuxSens() {
        // Arrange
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        conversions().ajouter(conversion(tenant, "MG", "G", "0.001"));

        // Act
        boolean inverse = conversions().existe(tenant, new CodeUnite("G"), new CodeUnite("MG"));

        // Assert
        assertThat(inverse).isTrue();
        assertThat(conversions().existe(tenant, new CodeUnite("MG"), new CodeUnite("G"))).isTrue();
        assertThat(conversions().existe(tenant, new CodeUnite("MG"), new CodeUnite("MCG"))).isFalse();
    }

    @Test
    default void doitRefuserLaPaireInverseDejaDefinie() {
        // Arrange
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        conversions().ajouter(conversion(tenant, "MG", "G", "0.001"));

        // Act & Assert
        assertThatThrownBy(() -> conversions().ajouter(conversion(tenant, "G", "MG", "1000")))
                .isInstanceOf(ConversionDejaDefinie.class);
    }

    @Test
    default void doitTenirLesConversionsDUnAutreTenantPourInvisibles() {
        // Arrange
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        conversions().ajouter(conversion(tenant, "MG", "G", "0.001"));
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        Page<ConversionUniteVue> page = lecture().lister(autre, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isZero();
        assertThat(conversions().existe(autre, new CodeUnite("MG"), new CodeUnite("G"))).isFalse();
        assertThat(lecture().table(autre).conversions()).isEmpty();
    }

    @Test
    default void doitListerParUniteSourcePuisCibleEnPages() {
        // Arrange
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        conversions().ajouter(conversion(tenant, "UI", "MU", "0.000001"));
        conversions().ajouter(conversion(tenant, "MG", "G", "0.001"));
        conversions().ajouter(conversion(tenant, "MCG", "MG", "0.001"));

        // Act
        Page<ConversionUniteVue> page = lecture().lister(tenant, new Pagination(1, 2));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).extracting(ConversionUniteVue::uniteSource).containsExactly("MCG", "MG");
        assertThat(page.elements().getFirst().facteur()).isEqualByComparingTo("0.001");
        assertThat(lecture().lister(tenant, new Pagination(2, 2)).elements()).extracting(ConversionUniteVue::uniteCible)
                .containsExactly("MU");
    }

    @Test
    default void doitRefuserDeLireUneTableAuDelaDeLaBorneDuReferentiel() {
        // Arrange
        LocataireId tenant = new LocataireId(UUID.randomUUID());
        java.util.stream.IntStream.rangeClosed(0, ConversionUniteLecture.MAXIMUM).forEach(rang ->
                conversions().ajouter(conversion(tenant, "U" + rang, "G", "1")));

        // Act & Assert
        assertThatThrownBy(() -> lecture().table(tenant)).isInstanceOf(VolumeDepasse.class);
    }
}
