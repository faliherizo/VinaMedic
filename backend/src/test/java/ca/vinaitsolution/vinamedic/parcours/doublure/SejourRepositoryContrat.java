package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.exception.SejourDejaExistant;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du dépôt des séjours, exécuté contre la doublure et contre Spring Data JPA / Hibernate (LSP, ADR 0009). */
public interface SejourRepositoryContrat {

    SejourRepository sejours();

    @Test
    default void doitRelireUnSejourAvecSaChronologieDansSonTenantSeulement() {
        // Arrange
        Sejour sejour = ParcoursFabrique.sejour(new LocataireId(UUID.randomUUID()), new InstallationRef(UUID.randomUUID()),
                "V-1001");
        sejour.transferer(new UniteRef(UUID.randomUUID()), ParcoursFabrique.ADMISSION.plusHours(5));
        sejours().ajouter(sejour);

        // Act
        Optional<Sejour> relu = sejours().parNumero(sejour.locataire(), sejour.contexte().installation(),
                sejour.contexte().numero());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(sejour);
        assertThat(sejours().parNumero(new LocataireId(UUID.randomUUID()), sejour.contexte().installation(),
                sejour.contexte().numero())).isEmpty();
    }

    @Test
    default void doitRelireLeProfilFixeALAdmission() {
        // Arrange
        Sejour sejour = ParcoursFabrique.sejour(new LocataireId(UUID.randomUUID()), new InstallationRef(UUID.randomUUID()), "V-1002");
        ProfilAdmission profil = new ProfilAdmission(Optional.of(new CodeSource("CLINIBASE", "F")), Optional.of(86));
        sejour.fixerProfil(profil);
        sejours().ajouter(sejour);

        // Act
        Optional<Sejour> relu = sejours().parNumero(sejour.locataire(), sejour.contexte().installation(), sejour.contexte().numero());

        // Assert
        assertThat(relu).get().extracting(Sejour::profil).isEqualTo(profil);
    }

    /** VM-20 (ADR 0063) : un séjour annulé se relit annulé, historique intact, pour refuser l'événement suivant. */
    @Test
    default void doitRelireUnSejourAnnuleAvecSonHistorique() {
        // Arrange
        Sejour sejour = ParcoursFabrique.sejour(new LocataireId(UUID.randomUUID()), new InstallationRef(UUID.randomUUID()), "V-1011");
        sejours().ajouter(sejour);
        sejour.annuler(NatureMouvement.ADMISSION, ParcoursFabrique.ADMISSION.plusHours(1));
        sejours().mettreAJour(sejour);

        // Act
        Optional<Sejour> relu = sejours().parNumero(sejour.locataire(), sejour.contexte().installation(), sejour.contexte().numero());

        // Assert
        assertThat(relu).get().satisfies(annule -> {
            assertThat(annule.estAnnule()).isTrue();
            assertThat(annule.historique()).isEqualTo(sejour.historique());
        });
    }

    @Test
    default void doitRefuserUnNumeroDeVisiteDejaPresentDansLInstallation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        InstallationRef installation = new InstallationRef(UUID.randomUUID());
        sejours().ajouter(ParcoursFabrique.sejour(locataire, installation, "V-1001"));
        Sejour doublon = ParcoursFabrique.sejour(locataire, installation, "V-1001");

        // Act & Assert
        assertThatExceptionOfType(SejourDejaExistant.class).isThrownBy(() -> sejours().ajouter(doublon));
    }

    @Test
    default void doitAccepterLeMemeNumeroDansUneAutreInstallation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        sejours().ajouter(ParcoursFabrique.sejour(locataire, new InstallationRef(UUID.randomUUID()), "V-1001"));
        Sejour autre = ParcoursFabrique.sejour(locataire, new InstallationRef(UUID.randomUUID()), "V-1001");

        // Act
        sejours().ajouter(autre);

        // Assert
        assertThat(sejours().parNumero(locataire, autre.contexte().installation(), autre.contexte().numero())).isPresent();
    }

    @Test
    default void doitConserverLesMouvementsEtLaSortieApresMiseAJour() {
        // Arrange
        Sejour sejour = ParcoursFabrique.sejour(new LocataireId(UUID.randomUUID()), new InstallationRef(UUID.randomUUID()),
                "V-2002");
        sejours().ajouter(sejour);
        sejour.transferer(new UniteRef(UUID.randomUUID()), ParcoursFabrique.ADMISSION.plusDays(1));
        sejour.sortir(ParcoursFabrique.ADMISSION.plusDays(3));

        // Act
        sejours().mettreAJour(sejour);

        // Assert
        assertThat(sejours().parNumero(sejour.locataire(), sejour.contexte().installation(), sejour.contexte().numero()))
                .get().usingRecursiveComparison().isEqualTo(sejour);
    }

    /** ST-16 a : le contexte clinique complété est relu tel quel. */
    @Test
    default void doitConserverLeContexteClinique() {
        // Arrange
        Sejour sejour = ParcoursFabrique.sejour(new LocataireId(UUID.randomUUID()), new InstallationRef(UUID.randomUUID()), "V-3003");
        sejours().ajouter(sejour);
        ContexteClinique clinique = new ContexteClinique(Optional.of(new ContexteClinique.Medecin(new CodeSource("CLINIBASE", "M1"),
                "Marie Tremblay")), Optional.of(new CodeSource("CLINIBASE", "MED")), Optional.of(new CodeSource("CLINIBASE", "ORTHO")),
                Optional.of(new ContexteClinique.Diagnostic("A41.9", "Sepsis", "I10C")));
        sejour.completerContexte(clinique);

        // Act
        sejours().mettreAJour(sejour);

        // Assert
        assertThat(sejours().parNumero(sejour.locataire(), sejour.contexte().installation(), sejour.contexte().numero())).get()
                .extracting(Sejour::clinique).isEqualTo(clinique);
    }

    @Test
    default void doitConserverLesMouvementsAnnulesEtLaSortieRecalculee() {
        // Arrange
        Sejour sejour = ParcoursFabrique.sejour(new LocataireId(UUID.randomUUID()), new InstallationRef(UUID.randomUUID()),
                "V-3003");
        sejours().ajouter(sejour);
        sejour.transferer(new UniteRef(UUID.randomUUID()), ParcoursFabrique.ADMISSION.plusHours(2));
        sejour.annuler(NatureMouvement.TRANSFERT, ParcoursFabrique.ADMISSION.plusHours(3));
        sejour.sortir(ParcoursFabrique.ADMISSION.plusDays(1));
        sejour.annuler(NatureMouvement.SORTIE, ParcoursFabrique.ADMISSION.plusDays(1).plusHours(1));

        // Act
        sejours().mettreAJour(sejour);

        // Assert
        assertThat(sejours().parNumero(sejour.locataire(), sejour.contexte().installation(), sejour.contexte().numero()))
                .get().usingRecursiveComparison().isEqualTo(sejour);
    }
}
