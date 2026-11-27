package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des paramètres de la pharmacie, exécuté contre la doublure et contre Spring Data JPA (LSP). */
public interface ParametresPharmacieContrat {

    ParametresPharmacieRepository parametres();

    @Test
    default void doitRendreDesParametresVidesAvantTouteDesignation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ParametresPharmacie lus = parametres().charger(locataire);

        // Assert
        assertThat(lus.designation()).isEqualTo(ParametresPharmacie.Designation.AUCUNE);
    }

    @Test
    default void doitRelireLaDesignationDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresPharmacie.Designation designation = new ParametresPharmacie.Designation(
                Optional.of(new CatalogueRef(UUID.randomUUID())), Optional.of(new CatalogueRef(UUID.randomUUID())));

        // Act
        parametres().enregistrer(new ParametresPharmacie(locataire, designation));

        // Assert
        assertThat(parametres().charger(locataire).designation()).isEqualTo(designation);
        assertThat(parametres().charger(new LocataireId(UUID.randomUUID())).designation())
                .isEqualTo(ParametresPharmacie.Designation.AUCUNE);
    }

    @Test
    default void doitRemplacerUneDesignationEtEnRetirerUne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CatalogueRef voies = new CatalogueRef(UUID.randomUUID());
        parametres().enregistrer(new ParametresPharmacie(locataire, new ParametresPharmacie.Designation(Optional.of(voies),
                Optional.of(new CatalogueRef(UUID.randomUUID())))));

        // Act
        parametres().enregistrer(new ParametresPharmacie(locataire, new ParametresPharmacie.Designation(Optional.of(voies),
                Optional.empty())));

        // Assert
        assertThat(parametres().charger(locataire).designation())
                .isEqualTo(new ParametresPharmacie.Designation(Optional.of(voies), Optional.empty()));
    }
}
