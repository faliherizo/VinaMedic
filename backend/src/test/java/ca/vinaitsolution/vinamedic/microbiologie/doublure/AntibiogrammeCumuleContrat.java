package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresPerimetreCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeCumuleLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.CompteurCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.CEFTRI;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.ECOLI;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.MERO;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.SAUR;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.SANG;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.SEJOUR_P1;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.SEMESTRE;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.URINE;
import static ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference.VANCO;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat de la lecture de l'antibiogramme cumulé (VM-14, § 6), exécuté contre la doublure (règles du domaine) et contre la
 * requête SQL sur PostgreSQL réel : mêmes compteurs, exactement, sur le jeu de référence calculé à la main (LSP).
 */
public interface AntibiogrammeCumuleContrat {

    AntibiogrammeRepository antibiogrammes();

    AntibiogrammeCumuleLecture lecture();

    private LocataireId jeu(LocataireId autre) {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        JeuCumulReference.enregistrer(locataire, autre, antibiogrammes()::ajouter, antibiogrammes()::ajouterVersion);
        return locataire;
    }

    private static CriteresPerimetreCumul perimetre(Set<UUID> specimens, Set<UUID> organismes, Set<UUID> exclus) {
        return new CriteresPerimetreCumul(SEMESTRE, Set.of(), specimens, organismes, exclus, Optional.empty());
    }

    @Test
    default void doitCompterLesPremiersIsolatsDuJeuDeReference() {
        // Arrange
        LocataireId locataire = jeu(new LocataireId(UUID.randomUUID()));

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(locataire, CriteresPerimetreCumul.de(SEMESTRE));

        // Assert
        assertThat(compteurs).containsExactlyInAnyOrder(new CompteurCumulVue(ECOLI, 5, CEFTRI, 3, 1, 1),
                new CompteurCumulVue(ECOLI, 5, MERO, 3, 0, 0), new CompteurCumulVue(SAUR, 1, VANCO, 1, 0, 0));
    }

    @Test
    default void doitDeterminerLePremierIsolatDansLeTypeDeSpecimenFiltre() {
        // Arrange
        LocataireId locataire = jeu(new LocataireId(UUID.randomUUID()));

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(locataire, perimetre(Set.of(URINE), Set.of(), Set.of()));

        // Assert
        assertThat(compteurs).containsExactlyInAnyOrder(new CompteurCumulVue(ECOLI, 4, CEFTRI, 3, 0, 1),
                new CompteurCumulVue(ECOLI, 4, MERO, 2, 0, 0));
    }

    @Test
    default void doitExclureLesSpecimensDeDepistageAvantLePremierIsolat() {
        // Arrange
        LocataireId locataire = jeu(new LocataireId(UUID.randomUUID()));

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(locataire, perimetre(Set.of(), Set.of(), Set.of(URINE)));

        // Assert
        assertThat(compteurs).containsExactlyInAnyOrder(new CompteurCumulVue(ECOLI, 1, CEFTRI, 0, 1, 0),
                new CompteurCumulVue(ECOLI, 1, MERO, 1, 0, 0), new CompteurCumulVue(SAUR, 1, VANCO, 1, 0, 0));
    }

    @Test
    default void doitFiltrerParOrganismeEtParTypeDeSpecimen() {
        // Arrange
        LocataireId locataire = jeu(new LocataireId(UUID.randomUUID()));

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(locataire, perimetre(Set.of(SANG), Set.of(SAUR), Set.of()));

        // Assert
        assertThat(compteurs).containsExactly(new CompteurCumulVue(SAUR, 1, VANCO, 1, 0, 0));
    }

    @Test
    default void doitNeRienCompterHorsDeLInstallationDemandee() {
        // Arrange
        LocataireId locataire = jeu(new LocataireId(UUID.randomUUID()));

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(locataire, new CriteresPerimetreCumul(SEMESTRE, Set.of(UUID.randomUUID()),
                Set.of(), Set.of(), Set.of(), Optional.empty()));

        // Assert
        assertThat(compteurs).isEmpty();
    }

    @Test
    default void doitRetenirLInstallationDuConnecteur() {
        // Arrange
        LocataireId locataire = jeu(new LocataireId(UUID.randomUUID()));

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(locataire, new CriteresPerimetreCumul(SEMESTRE,
                Set.of(AntibiogrammeFabrique.INSTALLATION), Set.of(), Set.of(), Set.of(), Optional.empty()));

        // Assert
        assertThat(compteurs).hasSize(3);
    }

    @Test
    default void doitAttribuerLIsolatALUniteOuSeTrouvaitLUsagerAuPrelevement() {
        // Arrange
        LocataireId locataire = jeu(new LocataireId(UUID.randomUUID()));
        PresenceUniteVue janvier = new PresenceUniteVue(SEJOUR_P1, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), LocalDateTime.parse("2026-01-01T00:00"),
                LocalDateTime.parse("2026-02-01T00:00"));

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(locataire, new CriteresPerimetreCumul(SEMESTRE, Set.of(), Set.of(), Set.of(),
                Set.of(), Optional.of(List.of(janvier))));

        // Assert
        assertThat(compteurs).containsExactlyInAnyOrder(new CompteurCumulVue(ECOLI, 1, CEFTRI, 0, 0, 1),
                new CompteurCumulVue(ECOLI, 1, MERO, 1, 0, 0));
    }

    @Test
    default void doitNeRienCompterSansPresenceDansLesUnitesDemandees() {
        // Arrange
        LocataireId locataire = jeu(new LocataireId(UUID.randomUUID()));

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(locataire, new CriteresPerimetreCumul(SEMESTRE, Set.of(), Set.of(), Set.of(),
                Set.of(), Optional.of(List.of())));

        // Assert
        assertThat(compteurs).isEmpty();
    }

    @Test
    default void doitIgnorerLesIsolatsDUnAutreTenant() {
        // Arrange
        LocataireId autre = new LocataireId(UUID.randomUUID());
        jeu(autre);

        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(autre, CriteresPerimetreCumul.de(SEMESTRE));

        // Assert
        assertThat(compteurs).containsExactly(new CompteurCumulVue(ECOLI, 1, CEFTRI, 0, 0, 1));
    }

    @Test
    default void doitNeRienRendreAUnTenantSansAntibiogramme() {
        // Act
        List<CompteurCumulVue> compteurs = lecture().compter(new LocataireId(UUID.randomUUID()), CriteresPerimetreCumul.de(SEMESTRE));

        // Assert
        assertThat(compteurs).isEmpty();
    }
}
