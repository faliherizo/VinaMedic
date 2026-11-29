package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.TypesChirurgie;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port des types de chirurgie (VM-11), exécuté contre la doublure et contre l'adaptateur du référentiel (LSP) : valeurs
 * du catalogue désigné, dans son ordre ; rien sans catalogue désigné.
 */
public interface TypesChirurgieContrat {

    /** Types d'un tenant qui a désigné, dans cet ordre, ORTHO-PTH puis COLORECTALE (libellé fr-CA = code). */
    TypesChirurgie designes(LocataireId locataire);

    /** Types d'un tenant qui n'a rien désigné. */
    TypesChirurgie nonDesignes(LocataireId locataire);

    @Test
    default void doitRendreLesTypesDuCatalogueDesigneDansSonOrdre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        TypesChirurgie types = designes(locataire);

        // Act
        List<TypeChirurgieVue> lus = types.types(locataire);

        // Assert
        assertThat(lus).containsExactly(new TypeChirurgieVue("ORTHO-PTH", Map.of("fr-CA", "ORTHO-PTH")),
                new TypeChirurgieVue("COLORECTALE", Map.of("fr-CA", "COLORECTALE")));
    }

    @Test
    default void doitNeRienRendreSansCatalogueDesigne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        TypesChirurgie types = nonDesignes(locataire);

        // Act
        List<TypeChirurgieVue> lus = types.types(locataire);

        // Assert
        assertThat(lus).isEmpty();
    }
}
