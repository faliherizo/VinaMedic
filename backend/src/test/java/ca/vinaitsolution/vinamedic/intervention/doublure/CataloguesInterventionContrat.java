package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@code CataloguesIntervention}, exécuté contre la doublure et contre l'adaptateur du référentiel sur PostgreSQL
 * (LSP) : catalogues désignés par tenant, valeurs par ordre puis code, valeur retirée listée hors vigueur, rien sans désignation.
 */
public interface CataloguesInterventionContrat {

    CataloguesIntervention catalogues();

    /** Désigne pour ce tenant : types DESESCALADE (1), ARRET (2), ANCIEN (3, retiré) ; résultats ACCEPTEE (1), REFUSEE (2). */
    void designer(LocataireId locataire);

    @Test
    default void doitListerLesTypesParOrdreEtMarquerLaValeurRetiree() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        designer(locataire);

        // Act
        var types = catalogues().types(locataire);

        // Assert
        assertThat(types).extracting(ValeurInterventionVue::code).containsExactly("DESESCALADE", "ARRET", "ANCIEN");
        assertThat(types).extracting(ValeurInterventionVue::estEnVigueur).containsExactly(true, true, false);
        assertThat(types.getFirst().libelles()).containsEntry("fr-CA", "Désescalade");
        assertThat(catalogues().resultats(locataire)).extracting(ValeurInterventionVue::code).containsExactly("ACCEPTEE", "REFUSEE");
        assertThat(catalogues().sontDesignes(locataire)).isTrue();
    }

    @Test
    default void doitNeRienRendreSansDesignation() {
        // Arrange
        LocataireId designe = new LocataireId(UUID.randomUUID());
        designer(designe);
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        boolean estDesigne = catalogues().sontDesignes(autre);

        // Assert
        assertThat(estDesigne).isFalse();
        assertThat(catalogues().types(autre)).isEmpty();
        assertThat(catalogues().resultats(autre)).isEmpty();
    }
}
