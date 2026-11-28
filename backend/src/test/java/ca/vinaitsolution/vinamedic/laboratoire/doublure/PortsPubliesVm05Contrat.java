package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatHistoriqueVue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat des deux lectures que le laboratoire publie pour VM-05 — résultat par origine, codes d'observation d'organisme —,
 * exécuté contre les adaptateurs et contre la doublure de la microbiologie (LSP) : tenant, système source et identifiant exacts.
 */
public interface PortsPubliesVm05Contrat {

    HistoriqueResultats historique();

    CataloguesLaboratoire catalogues();

    /** Le tenant de l'essai. */
    LocataireId tenant();

    /** Système source des résultats reçus par {@link #recevoir(String)}. */
    String systemeSource();

    /** Un résultat de cet identifiant, reçu du système source dans le tenant ; rend son identifiant. */
    UUID recevoir(String identifiantSource);

    /** Le tenant désigne ces codes d'observation d'organisme. */
    void designer(List<String> codes);

    @Test
    default void doitRendreLeResultatDeCetteOrigineDansSonTenant() {
        // Arrange
        String identifiant = "R-" + UUID.randomUUID();
        UUID resultat = recevoir(identifiant);

        // Act
        Optional<ResultatHistoriqueVue> lu = historique().parOrigine(tenant(), systemeSource(), identifiant);

        // Assert
        assertThat(lu).hasValueSatisfying(vue -> assertThat(vue.resultat()).isEqualTo(resultat));
    }

    @Test
    default void doitIgnorerLeResultatDUnAutreTenant() {
        // Arrange
        String identifiant = "R-" + UUID.randomUUID();
        recevoir(identifiant);

        // Act
        Optional<ResultatHistoriqueVue> lu = historique().parOrigine(new LocataireId(UUID.randomUUID()), systemeSource(),
                identifiant);

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    default void doitIgnorerLeResultatDUnAutreSystemeSource() {
        // Arrange
        String identifiant = "R-" + UUID.randomUUID();
        recevoir(identifiant);

        // Act
        Optional<ResultatHistoriqueVue> lu = historique().parOrigine(tenant(), "AUTRE-SIL", identifiant);

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    default void doitRendreLesCodesDObservationDesignesDansSonTenantSeulement() {
        // Arrange
        designer(List.of("11475-1", "ORG"));

        // Act
        List<String> codes = catalogues().codesObservationOrganisme(tenant());

        // Assert
        assertThat(codes).containsExactly("11475-1", "ORG");
        assertThat(catalogues().codesObservationOrganisme(new LocataireId(UUID.randomUUID()))).isEmpty();
    }
}
