package ca.vinaitsolution.vinamedic.rapport.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CodeModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.LibellesRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeModele;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Modèle de rapport préconfiguré (EF-05) : création, modification sur la version lue, invariants. */
class ModeleRapportTest {

    private static final Instant CREE_LE = Instant.parse("2026-06-15T14:00:00Z");
    private static final Instant MODIFIE_LE = Instant.parse("2026-06-16T09:00:00Z");
    private static final Acteur SUPERUTILISATRICE = new Acteur("superutilisatrice");
    private static final Acteur PHARMACIEN = new Acteur("pharmacien");
    private static final ModeleRapport.Identite IDENTITE = new ModeleRapport.Identite(new ModeleRapportId(UUID.randomUUID()),
            new LocataireId(UUID.randomUUID()), new CodeModeleRapport("CONSO-90J"));
    private static final ModeleRapport.Definition CONSOMMATION = new ModeleRapport.Definition(
            new LibellesRapport(Map.of("fr-CA", "Consommation 90 jours")),
            new CriteresRapport(TypeRapport.CONSOMMATION, FiltresRapport.AUCUN, Optional.of("MOLECULE")), PeriodeModele.glissante(90));
    private static final ModeleRapport.Definition ALERTES = new ModeleRapport.Definition(
            new LibellesRapport(Map.of("fr-CA", "Alertes 30 jours")),
            new CriteresRapport(TypeRapport.ALERTES, FiltresRapport.AUCUN, Optional.empty()), PeriodeModele.glissante(30));

    @Test
    void doitCreerUnModeleALaVersionInitialeParSonAuteur() {
        // Act
        ModeleRapport modele = ModeleRapport.creer(IDENTITE, CONSOMMATION, SUPERUTILISATRICE, CREE_LE);

        // Assert
        assertThat(modele.revision().auteur()).contains(SUPERUTILISATRICE);
    }

    @Test
    void doitRetenirLaVersionChargeeALaCreation() {
        // Act
        ModeleRapport modele = ModeleRapport.creer(IDENTITE, CONSOMMATION, SUPERUTILISATRICE, CREE_LE);

        // Assert
        assertThat(modele.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitConserverLIdentiteEtLaDefinition() {
        // Act
        ModeleRapport modele = ModeleRapport.creer(IDENTITE, CONSOMMATION, SUPERUTILISATRICE, CREE_LE);

        // Assert
        assertThat(modele.identite()).isEqualTo(IDENTITE);
        assertThat(modele.definition()).isEqualTo(CONSOMMATION);
    }

    @Test
    void doitRemplacerLaDefinitionSurLaVersionLue() {
        // Arrange
        ModeleRapport modele = ModeleRapport.creer(IDENTITE, CONSOMMATION, SUPERUTILISATRICE, CREE_LE);

        // Act
        modele.modifier(ALERTES, new Modification(VersionAgregat.INITIALE, PHARMACIEN, MODIFIE_LE));

        // Assert
        assertThat(modele.definition()).isEqualTo(ALERTES);
        assertThat(modele.revision().version()).isEqualTo(VersionAgregat.INITIALE.suivante());
        assertThat(modele.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitRefuserUneModificationSurUneVersionDepassee() {
        // Arrange
        ModeleRapport modele = ModeleRapport.creer(IDENTITE, CONSOMMATION, SUPERUTILISATRICE, CREE_LE);
        modele.modifier(ALERTES, new Modification(VersionAgregat.INITIALE, PHARMACIEN, MODIFIE_LE));

        // Act & Assert
        assertThatThrownBy(() -> modele.modifier(CONSOMMATION, new Modification(VersionAgregat.INITIALE, SUPERUTILISATRICE,
                MODIFIE_LE))).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitExigerUneDefinitionNouvelle() {
        // Arrange
        ModeleRapport modele = ModeleRapport.creer(IDENTITE, CONSOMMATION, SUPERUTILISATRICE, CREE_LE);
        Modification modification = new Modification(VersionAgregat.INITIALE, PHARMACIEN, MODIFIE_LE);

        // Act & Assert
        assertThatThrownBy(() -> modele.modifier(null, modification)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLIdentiteALaReconstitution() {
        // Act & Assert
        assertThatThrownBy(() -> ModeleRapport.creer(null, CONSOMMATION, SUPERUTILISATRICE, CREE_LE))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLaDefinitionALaReconstitution() {
        // Act & Assert
        assertThatThrownBy(() -> ModeleRapport.creer(IDENTITE, null, SUPERUTILISATRICE, CREE_LE))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLaRevisionALaReconstitution() {
        // Act & Assert
        assertThatThrownBy(() -> new ModeleRapport(IDENTITE, CONSOMMATION, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLeModeleDeLIdentite() {
        // Act & Assert
        assertThatThrownBy(() -> new ModeleRapport.Identite(null, IDENTITE.locataire(), IDENTITE.code()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLeTenantDeLIdentite() {
        // Act & Assert
        assertThatThrownBy(() -> new ModeleRapport.Identite(IDENTITE.id(), null, IDENTITE.code()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLeCodeDeLIdentite() {
        // Act & Assert
        assertThatThrownBy(() -> new ModeleRapport.Identite(IDENTITE.id(), IDENTITE.locataire(), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLesLibellesDeLaDefinition() {
        // Act & Assert
        assertThatThrownBy(() -> new ModeleRapport.Definition(null, CONSOMMATION.criteres(), CONSOMMATION.periode()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLesCriteresDeLaDefinition() {
        // Act & Assert
        assertThatThrownBy(() -> new ModeleRapport.Definition(CONSOMMATION.libelles(), null, CONSOMMATION.periode()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLaPeriodeDeLaDefinition() {
        // Act & Assert
        assertThatThrownBy(() -> new ModeleRapport.Definition(CONSOMMATION.libelles(), CONSOMMATION.criteres(), null))
                .isInstanceOf(NullPointerException.class);
    }
}
