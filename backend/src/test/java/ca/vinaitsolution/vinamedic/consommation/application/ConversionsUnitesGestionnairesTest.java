package ca.vinaitsolution.vinamedic.consommation.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.consommation.application.commande.DefinirConversionUniteCommande;
import ca.vinaitsolution.vinamedic.consommation.application.commande.gestionnaire.DefinirConversionUniteGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.requete.ListerConversionsUnitesRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.ListerConversionsUnitesGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionDejaDefinie;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionsTropNombreuses;
import ca.vinaitsolution.vinamedic.consommation.doublure.ConversionUnitesContrat;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ConversionUniteId;
import ca.vinaitsolution.vinamedic.consommation.doublure.ConversionUnitesMemoire;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Conversions d'unités du tenant : définition en ajout seul, unicité non orientée, erreurs par champ (CA-10). */
class ConversionsUnitesGestionnairesTest {

    private static final UUID IDENTIFIANT = UUID.fromString("00000000-0000-4000-8000-00000000c0f1");

    private final ConversionUnitesMemoire conversions = SourcesApplication.conversions();
    private final DefinirConversionUniteGestionnaire definition = new DefinirConversionUniteGestionnaire(conversions,
            () -> IDENTIFIANT, new HorlogeReglable(Instant.parse("2026-11-28T15:00:00Z")));

    @Test
    void doitDefinirLaConversionEtLaRendreLisible() {
        // Arrange
        DefinirConversionUniteCommande commande = new DefinirConversionUniteCommande(TENANT, "UI", "MU", new BigDecimal("0.000001"));

        // Act
        ConversionUniteId id = definition.traiter(commande);

        // Assert
        assertThat(id).isEqualTo(new ConversionUniteId(IDENTIFIANT));
        Page<ConversionUniteVue> page = new ListerConversionsUnitesGestionnaire(conversions)
                .traiter(new ListerConversionsUnitesRequete(TENANT, new Pagination(1, 20)));
        assertThat(page.elements()).extracting(ConversionUniteVue::uniteSource).containsExactly("MG", "UI");
        assertThat(page.elements().get(1).facteur()).isEqualByComparingTo("0.000001");
    }

    @Test
    void doitRefuserLaPaireDejaDefinieDansLAutreSens() {
        // Arrange
        DefinirConversionUniteCommande commande = new DefinirConversionUniteCommande(TENANT, "G", "MG", new BigDecimal("1000"));

        // Act & Assert
        assertThatThrownBy(() -> definition.traiter(commande)).isInstanceOf(ConversionDejaDefinie.class);
    }

    @Test
    void doitRapporterChaqueChampInvalideEnUneFois() {
        // Arrange
        DefinirConversionUniteCommande commande = new DefinirConversionUniteCommande(TENANT, "mg", null, BigDecimal.ZERO);

        // Act & Assert
        assertThatThrownBy(() -> definition.traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("uniteSource", "consommation.conversion.unite-invalide"),
                        new ErreurChamp("uniteCible", "consommation.conversion.unite-invalide"),
                        new ErreurChamp("facteur", "consommation.conversion.facteur-invalide")));
    }

    @Test
    void doitRefuserDeuxUnitesIdentiques() {
        // Arrange
        DefinirConversionUniteCommande commande = new DefinirConversionUniteCommande(TENANT, "G", "G", BigDecimal.ONE);

        // Act & Assert
        assertThatThrownBy(() -> definition.traiter(commande)).isInstanceOfSatisfying(ValidationEchouee.class, erreur ->
                assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("uniteCible",
                        "consommation.conversion.unites-identiques")));
    }

    @Test
    void doitRefuserUneConversionAuDelaDeLaBorneDuReferentiel() {
        // Arrange
        ConversionUnitesMemoire pleines = new ConversionUnitesMemoire();
        java.util.stream.IntStream.range(0, DefinirConversionUniteGestionnaire.CONVERSIONS_MAXIMUM).forEach(rang ->
                pleines.ajouter(ConversionUnitesContrat.conversion(TENANT, "U" + rang, "G", "1")));
        DefinirConversionUniteGestionnaire gestionnaire = new DefinirConversionUniteGestionnaire(pleines, () -> IDENTIFIANT,
                new HorlogeReglable(Instant.parse("2026-11-28T15:00:00Z")));

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(new DefinirConversionUniteCommande(TENANT, "MG", "G",
                new BigDecimal("0.001")))).isInstanceOf(ConversionsTropNombreuses.class);
    }
}
