package ca.vinaitsolution.vinamedic.rapport.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.application.port.ModeleRapportLecture;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportExistant;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportIntrouvable;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModelesRapportComplets;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.rapport.doublure.RapportFabrique.INTERVENTIONS_ANNEE;
import static ca.vinaitsolution.vinamedic.rapport.doublure.RapportFabrique.PHARMACIEN;
import static ca.vinaitsolution.vinamedic.rapport.doublure.RapportFabrique.SUPERUTILISATRICE;
import static ca.vinaitsolution.vinamedic.rapport.doublure.RapportFabrique.modele;
import static ca.vinaitsolution.vinamedic.rapport.doublure.RapportFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Contrat des ports des modèles de rapport (VM-15), exécuté contre la doublure et contre Spring Data JPA / SQL sur PostgreSQL réel
 * (LSP) : relu à l'identique, code unique, borne de 200, écriture conditionnelle à la version chargée, isolement du tenant.
 */
public interface ModeleRapportContrat {

    ModeleRapportRepository modeles();

    ModeleRapportLecture lecture();

    private static LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Test
    default void doitRelireUnModeleALIdentique() {
        // Arrange
        LocataireId locataire = tenant();
        ModeleRapport ajoute = modele(locataire, "CONSO-90J");
        modeles().ajouter(ajoute);

        // Act
        Optional<ModeleRapport> relu = modeles().parId(locataire, ajoute.identite().id());

        // Assert
        assertThat(relu).hasValueSatisfying(modele -> {
            assertThat(modele.definition()).isEqualTo(ajoute.definition());
            assertThat(modele.identite()).isEqualTo(ajoute.identite());
            assertThat(modele.revision().version()).isEqualTo(VersionAgregat.INITIALE);
            assertThat(modele.revision().auteur()).contains(SUPERUTILISATRICE);
        });
    }

    @Test
    default void doitListerLesModelesDuTenantParCodeEnVues() {
        // Arrange
        LocataireId locataire = tenant();
        modeles().ajouter(modele(locataire, "ZETA"));
        modeles().ajouter(modele(locataire, "ALPHA"));
        modeles().ajouter(modele(tenant(), "AUTRE"));

        // Act
        List<ModeleRapportVue> vues = lecture().lister(locataire);

        // Assert
        assertThat(vues).extracting(ModeleRapportVue::code).containsExactly("ALPHA", "ZETA");
        assertThat(vues.getFirst().filtres()).containsEntry("classesAtc", List.of("J01C", "J01D"));
        assertThat(vues.getFirst().regroupement()).contains("CLASSE_ATC");
        assertThat(vues.getFirst().periode().joursGlissants()).contains(90);
        assertThat(vues.getFirst().type()).isEqualTo("CONSOMMATION");
    }

    @Test
    default void doitTaireUnModeleDUnAutreTenant() {
        // Arrange
        ModeleRapport ajoute = modele(tenant(), "CONSO-90J");
        modeles().ajouter(ajoute);

        // Act
        Optional<ModeleRapport> relu = modeles().parId(tenant(), ajoute.identite().id());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitRefuserUnSecondModeleDeMemeCode() {
        // Arrange
        LocataireId locataire = tenant();
        modeles().ajouter(modele(locataire, "DOUBLE"));

        // Act & Assert
        assertThatThrownBy(() -> modeles().ajouter(modele(locataire, "DOUBLE"))).isInstanceOf(ModeleRapportExistant.class);
    }

    @Test
    default void doitAdmettreUnMemeCodeDansDeuxTenants() {
        // Arrange
        modeles().ajouter(modele(tenant(), "PARTAGE"));
        LocataireId autre = tenant();
        ModeleRapport second = modele(autre, "PARTAGE");

        // Act
        modeles().ajouter(second);

        // Assert
        assertThat(modeles().parId(autre, second.identite().id())).isPresent();
    }

    @Test
    default void doitBornerLesModelesDuTenant() {
        // Arrange
        LocataireId locataire = tenant();
        IntStream.range(0, ModeleRapport.MODELES_MAXIMAUX).forEach(rang -> modeles().ajouter(modele(locataire, "M" + rang)));

        // Act & Assert
        assertThatThrownBy(() -> modeles().ajouter(modele(locataire, "M-EN-TROP"))).isInstanceOf(ModelesRapportComplets.class);
    }

    @Test
    default void doitEnregistrerUneModificationSurLaVersionChargee() {
        // Arrange
        LocataireId locataire = tenant();
        ModeleRapport ajoute = modele(locataire, "CONSO-90J");
        modeles().ajouter(ajoute);
        ModeleRapport charge = modeles().parId(locataire, ajoute.identite().id()).orElseThrow();
        charge.modifier(INTERVENTIONS_ANNEE, modification(VersionAgregat.INITIALE, PHARMACIEN));

        // Act
        modeles().enregistrer(charge);

        // Assert
        ModeleRapport relu = modeles().parId(locataire, ajoute.identite().id()).orElseThrow();
        assertThat(relu.definition()).isEqualTo(INTERVENTIONS_ANNEE);
        assertThat(relu.revision().version()).isEqualTo(VersionAgregat.INITIALE.suivante());
        assertThat(relu.revision().auteur()).contains(PHARMACIEN);
        assertThat(lecture().lister(locataire).getFirst().periode().du()).contains(LocalDate.parse("2026-01-01"));
    }

    @Test
    default void doitRefuserUneModificationSurUneVersionDepasseeEnNommantLAuteur() {
        // Arrange
        LocataireId locataire = tenant();
        ModeleRapport ajoute = modele(locataire, "CONSO-90J");
        modeles().ajouter(ajoute);
        ModeleRapport premier = modeles().parId(locataire, ajoute.identite().id()).orElseThrow();
        ModeleRapport second = modeles().parId(locataire, ajoute.identite().id()).orElseThrow();
        premier.modifier(INTERVENTIONS_ANNEE, modification(VersionAgregat.INITIALE, PHARMACIEN));
        modeles().enregistrer(premier);
        second.modifier(INTERVENTIONS_ANNEE, modification(VersionAgregat.INITIALE, SUPERUTILISATRICE));

        // Act & Assert
        assertThatThrownBy(() -> modeles().enregistrer(second)).isInstanceOf(ModificationConcurrente.class)
                .hasFieldOrPropertyWithValue("sujetAuteur", Optional.of(PHARMACIEN.sujet()));
    }

    @Test
    default void doitRefuserDEnregistrerUnModeleInconnu() {
        // Arrange
        ModeleRapport inconnu = modele(tenant(), "INCONNU");

        // Act & Assert
        assertThatThrownBy(() -> modeles().enregistrer(inconnu)).isInstanceOf(ModeleRapportIntrouvable.class);
    }
}
