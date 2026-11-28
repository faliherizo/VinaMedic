package ca.vinaitsolution.vinamedic.laboratoire.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CodesObservation;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireMemoire;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.publication.adaptateur.CataloguesLaboratoireAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Port publié des catalogues du laboratoire : ce que le tenant a désigné, rien s'il n'a rien désigné. */
class CataloguesLaboratoireAdaptateurTest {

    private final LaboratoireMemoire memoire = new LaboratoireMemoire();
    private final CataloguesLaboratoireAdaptateur catalogues = new CataloguesLaboratoireAdaptateur(memoire);
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Test
    void doitRendreLesCataloguesDesignesParLeTenant() {
        // Arrange
        UUID specimens = UUID.randomUUID();
        UUID organismes = UUID.randomUUID();
        memoire.enregistrer(new ParametresLaboratoire(locataire, new ParametresLaboratoire.Designation(
                Optional.of(new CatalogueRef(specimens)), Optional.of(new CatalogueRef(organismes)), CodesObservation.aucun())));

        // Act
        Optional<String> lu = catalogues.catalogueOrganismes(locataire);

        // Assert
        assertThat(lu).contains(organismes.toString());
        assertThat(catalogues.catalogueSpecimens(locataire)).contains(specimens.toString());
    }

    @Test
    void doitRendreLesCodesDObservationDOrganismeDuTenant() {
        // Arrange
        memoire.enregistrer(new ParametresLaboratoire(locataire, new ParametresLaboratoire.Designation(Optional.empty(),
                Optional.empty(), new CodesObservation(List.of("11475-1", "ORG")))));

        // Act
        List<String> codes = catalogues.codesObservationOrganisme(locataire);

        // Assert
        assertThat(codes).containsExactly("11475-1", "ORG");
    }

    @Test
    void doitNeRienRendreSansDesignation() {
        // Act
        Optional<String> organismes = catalogues.catalogueOrganismes(locataire);

        // Assert
        assertThat(organismes).isEmpty();
        assertThat(catalogues.catalogueSpecimens(locataire)).isEmpty();
    }
}
