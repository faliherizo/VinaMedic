package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.UsagersEnSejourVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteClinique;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ProfilAdmission;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat du port publié des séjours en cours (VM-09), exécuté contre la doublure et contre l'adaptateur SQL (LSP) : unité du
 * dernier mouvement effectif, sortie exclue, spécialité exacte, dernier séjour d'un usager, lot marqué au-delà de la limite,
 * tenant étanche, identifiants mal formés sans effet.
 */
public interface SejoursEnCoursContrat {

    SejourRepository sejours();

    SejoursEnCours port();

    @Test
    default void doitRendreLesSejoursEnCoursDeLUniteDuDernierMouvementParAdmission() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID unite = UUID.randomUUID();
        Sejour premier = admettre(locataire, UUID.randomUUID(), unite, "2026-11-01T09:00");
        Sejour second = admettre(locataire, UUID.randomUUID(), unite, "2026-11-03T09:00");
        Sejour transfere = admettre(locataire, UUID.randomUUID(), unite, "2026-11-02T09:00");
        transfere.transferer(new UniteRef(UUID.randomUUID()), LocalDateTime.parse("2026-11-04T10:00"));
        sejours().mettreAJour(transfere);
        Sejour sorti = admettre(locataire, UUID.randomUUID(), unite, "2026-11-02T10:00");
        sorti.sortir(LocalDateTime.parse("2026-11-05T11:00"));
        sejours().mettreAJour(sorti);

        // Act
        LotSejoursEnCoursVue lot = port().dansLUnite(locataire, unite.toString(), 10);

        // Assert
        assertThat(lot.depasse()).isFalse();
        assertThat(lot.sejours()).extracting(SejourEnCoursVue::id, vue -> vue.localisation().uniteId(), vue -> vue.localisation().depuis())
                .containsExactly(tuple(premier.id().valeur(), Optional.of(unite), Optional.of(LocalDateTime.parse("2026-11-01T09:00"))),
                        tuple(second.id().valeur(), Optional.of(unite), Optional.of(LocalDateTime.parse("2026-11-03T09:00"))));
        assertThat(lot.sejours().getFirst().patientId()).isEqualTo(premier.contexte().patient().valeur());
        assertThat(lot.sejours().getFirst().installationId()).isEqualTo(premier.contexte().installation().valeur());
    }

    @Test
    default void doitMarquerLeLotDepasseSansRendrePlusQueLaLimite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID unite = UUID.randomUUID();
        admettre(locataire, UUID.randomUUID(), unite, "2026-11-01T09:00");
        admettre(locataire, UUID.randomUUID(), unite, "2026-11-02T09:00");
        admettre(locataire, UUID.randomUUID(), unite, "2026-11-03T09:00");

        // Act
        LotSejoursEnCoursVue lot = port().dansLUnite(locataire, unite.toString(), 2);

        // Assert
        assertThat(lot.depasse()).isTrue();
        assertThat(lot.sejours()).hasSize(2);
    }

    @Test
    default void doitReunirLesUsagersEnSejourDePlusieursUnitesSansDoublon() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID medecine = UUID.randomUUID();
        UUID chirurgie = UUID.randomUUID();
        UUID premier = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        admettre(locataire, premier, medecine, "2026-11-01T09:00");
        admettre(locataire, premier, chirurgie, "2026-11-01T10:00");
        admettre(locataire, second, chirurgie, "2026-11-02T09:00");
        admettre(locataire, UUID.randomUUID(), UUID.randomUUID(), "2026-11-03T09:00");

        // Act
        UsagersEnSejourVue usagers = port().usagersDansLesUnites(locataire, Set.of(medecine.toString(), chirurgie.toString(), "illisible"),
                10);

        // Assert
        assertThat(usagers.depasse()).isFalse();
        assertThat(usagers.patients()).containsExactlyInAnyOrder(premier, second);
    }

    @Test
    default void doitOmettreLUsagerTransfereHorsDeLUniteOuSorti() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID unite = UUID.randomUUID();
        UUID present = UUID.randomUUID();
        admettre(locataire, present, unite, "2026-11-01T09:00");
        Sejour transfere = admettre(locataire, UUID.randomUUID(), unite, "2026-11-02T09:00");
        transfere.transferer(new UniteRef(UUID.randomUUID()), LocalDateTime.parse("2026-11-04T10:00"));
        sejours().mettreAJour(transfere);
        Sejour sorti = admettre(locataire, UUID.randomUUID(), unite, "2026-11-02T10:00");
        sorti.sortir(LocalDateTime.parse("2026-11-05T11:00"));
        sejours().mettreAJour(sorti);

        // Act
        UsagersEnSejourVue usagers = port().usagersDansLesUnites(locataire, Set.of(unite.toString()), 10);

        // Assert
        assertThat(usagers.patients()).containsExactly(present);
    }

    @Test
    default void doitMarquerDepasseAuDelaDeLaLimiteDUsagers() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID medecine = UUID.randomUUID();
        UUID chirurgie = UUID.randomUUID();
        admettre(locataire, UUID.randomUUID(), medecine, "2026-11-01T09:00");
        admettre(locataire, UUID.randomUUID(), medecine, "2026-11-02T09:00");
        admettre(locataire, UUID.randomUUID(), chirurgie, "2026-11-03T09:00");

        // Act
        UsagersEnSejourVue usagers = port().usagersDansLesUnites(locataire, Set.of(medecine.toString(), chirurgie.toString()), 2);

        // Assert
        assertThat(usagers.depasse()).isTrue();
        assertThat(usagers.patients()).hasSize(2);
    }

    @Test
    default void doitTaireLesUsagersDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID medecine = UUID.randomUUID();
        admettre(locataire, UUID.randomUUID(), medecine, "2026-11-01T09:00");

        // Act
        UsagersEnSejourVue ailleurs = port().usagersDansLesUnites(new LocataireId(UUID.randomUUID()), Set.of(medecine.toString()), 10);

        // Assert
        assertThat(ailleurs).isEqualTo(UsagersEnSejourVue.AUCUN);
    }

    @Test
    default void doitNeRendreAucunUsagerSansUniteLisible() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        admettre(locataire, UUID.randomUUID(), UUID.randomUUID(), "2026-11-01T09:00");

        // Act
        UsagersEnSejourVue usagers = port().usagersDansLesUnites(locataire, Set.of("pas-un-uuid"), 10);

        // Assert
        assertThat(usagers).isEqualTo(UsagersEnSejourVue.AUCUN);
    }

    @Test
    default void doitRefuserUneLimiteDUsagersHorsBornes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> port().usagersDansLesUnites(locataire, Set.of(UUID.randomUUID().toString()), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    default void doitRendreLesSejoursEnCoursDeLaSpecialiteAvecLeurContexteClinique() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Sejour medecine = admettre(locataire, UUID.randomUUID(), UUID.randomUUID(), "2026-11-01T09:00");
        medecine.completerContexte(new ContexteClinique(Optional.of(new ContexteClinique.Medecin(new CodeSource("ADT", "MD-1"), "Dre Test")),
                Optional.of(new CodeSource("ADT", "MED")), Optional.of(new CodeSource("ADT", "PNEU")), Optional.empty()));
        medecine.fixerProfil(new ProfilAdmission(Optional.of(new CodeSource("ADT", "F")), Optional.of(78)));
        sejours().mettreAJour(medecine);
        Sejour chirurgie = admettre(locataire, UUID.randomUUID(), UUID.randomUUID(), "2026-11-01T10:00");
        chirurgie.completerContexte(new ContexteClinique(Optional.empty(), Optional.of(new CodeSource("ADT", "CHIR")), Optional.empty(),
                Optional.empty()));
        sejours().mettreAJour(chirurgie);

        // Act
        LotSejoursEnCoursVue lot = port().deLaSpecialite(locataire, "MED", 10);

        // Assert
        assertThat(lot.sejours()).singleElement().satisfies(sejour -> {
            assertThat(sejour.id()).isEqualTo(medecine.id().valeur());
            assertThat(sejour.clinique().medecin()).contains(new CliniqueVue.MedecinVue("MD-1", "Dre Test"));
            assertThat(sejour.clinique().specialite()).map(CliniqueVue.CodeVue::code).contains("MED");
            assertThat(sejour.clinique().motif()).map(CliniqueVue.CodeVue::code).contains("PNEU");
            assertThat(sejour.clinique().profil().sexe()).contains("F");
            assertThat(sejour.clinique().profil().age()).contains(78);
            assertThat(sejour.periode().admisLe()).isEqualTo(LocalDateTime.parse("2026-11-01T09:00"));
            assertThat(sejour.periode().sortiLe()).isEmpty();
        });
    }

    @Test
    default void doitRendreLeDernierSejourDeChaqueUsagerSortiCompris() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID patient = UUID.randomUUID();
        Sejour ancien = admettre(locataire, patient, UUID.randomUUID(), "2026-10-01T09:00");
        ancien.sortir(LocalDateTime.parse("2026-10-05T09:00"));
        sejours().mettreAJour(ancien);
        Sejour recent = admettre(locataire, patient, UUID.randomUUID(), "2026-11-01T09:00");
        recent.sortir(LocalDateTime.parse("2026-11-06T09:00"));
        sejours().mettreAJour(recent);

        // Act
        List<SejourEnCoursVue> derniers = port().derniersDe(locataire, Set.of(patient.toString(), UUID.randomUUID().toString(),
                "pas-un-uuid"));

        // Assert
        assertThat(derniers).singleElement().satisfies(sejour -> {
            assertThat(sejour.id()).isEqualTo(recent.id().valeur());
            assertThat(sejour.periode().sortiLe()).contains(LocalDateTime.parse("2026-11-06T09:00"));
            assertThat(sejour.localisation()).isEqualTo(SejourEnCoursVue.Localisation.AUCUNE);
        });
        assertThat(port().derniersDe(new LocataireId(UUID.randomUUID()), Set.of(patient.toString()))).isEmpty();
        assertThat(port().derniersDe(locataire, Set.of())).isEmpty();
    }

    @Test
    default void doitRendreLesSpecialitesDistinctesDesSejoursEnCours() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        specialite(admettre(locataire, UUID.randomUUID(), UUID.randomUUID(), "2026-11-01T09:00"), "MED");
        specialite(admettre(locataire, UUID.randomUUID(), UUID.randomUUID(), "2026-11-01T10:00"), "MED");
        specialite(admettre(locataire, UUID.randomUUID(), UUID.randomUUID(), "2026-11-01T11:00"), "CARD");
        Sejour sorti = admettre(locataire, UUID.randomUUID(), UUID.randomUUID(), "2026-11-01T12:00");
        specialite(sorti, "ORTHO");
        sorti.sortir(LocalDateTime.parse("2026-11-02T12:00"));
        sejours().mettreAJour(sorti);

        // Act
        List<CliniqueVue.CodeVue> specialites = port().specialitesEnCours(locataire);

        // Assert
        assertThat(specialites).extracting(CliniqueVue.CodeVue::systeme, CliniqueVue.CodeVue::code)
                .containsExactly(tuple("ADT", "CARD"), tuple("ADT", "MED"));
    }

    @Test
    default void doitTaireUnAutreTenantEtLesIdentifiantsMalFormes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID unite = UUID.randomUUID();
        specialite(admettre(locataire, UUID.randomUUID(), unite, "2026-11-01T09:00"), "MED");

        // Act
        LotSejoursEnCoursVue autreTenant = port().dansLUnite(new LocataireId(UUID.randomUUID()), unite.toString(), 10);

        // Assert
        assertThat(autreTenant.sejours()).isEmpty();
        assertThat(port().dansLUnite(locataire, "pas-un-uuid", 10).sejours()).isEmpty();
        assertThat(port().dansLUnite(locataire, null, 10).sejours()).isEmpty();
        assertThat(port().deLaSpecialite(locataire, "M E D", 10).sejours()).isEmpty();
        assertThat(port().deLaSpecialite(locataire, null, 10).sejours()).isEmpty();
        assertThat(port().deLaSpecialite(new LocataireId(UUID.randomUUID()), "MED", 10).sejours()).isEmpty();
    }

    @Test
    default void doitExclureLeSejourDontLAdmissionEstAnnulee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID unite = UUID.randomUUID();
        UUID patient = UUID.randomUUID();
        Sejour annule = admettre(locataire, patient, unite, "2026-11-01T09:00");
        specialite(annule, "MED");
        annule.annuler(NatureMouvement.ADMISSION, LocalDateTime.parse("2026-11-01T10:00"));
        sejours().mettreAJour(annule);

        // Act
        LotSejoursEnCoursVue unitee = port().dansLUnite(locataire, unite.toString(), 10);

        // Assert
        assertThat(unitee.sejours()).isEmpty();
        assertThat(port().deLaSpecialite(locataire, "MED", 10).sejours()).isEmpty();
        assertThat(port().derniersDe(locataire, Set.of(patient.toString()))).isEmpty();
        assertThat(port().specialitesEnCours(locataire)).isEmpty();
    }

    @Test
    default void doitRefuserUneLimiteHorsBornes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> port().dansLUnite(locataire, UUID.randomUUID().toString(), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    default void doitRefuserUneLimiteAuDelaDuMaximum() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> port().deLaSpecialite(locataire, "MED", SejoursEnCours.LIMITE_MAXIMALE + 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    default void doitRefuserTropDUsagersALaFois() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Set<String> trop = java.util.stream.IntStream.rangeClosed(0, SejoursEnCours.LIMITE_MAXIMALE)
                .mapToObj(rang -> UUID.randomUUID().toString()).collect(java.util.stream.Collectors.toSet());

        // Act & Assert
        assertThatThrownBy(() -> port().derniersDe(locataire, trop)).isInstanceOf(IllegalArgumentException.class);
    }

    private Sejour admettre(LocataireId locataire, UUID patient, UUID unite, String admission) {
        Sejour sejour = Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(new PatientRef(patient),
                new InstallationRef(UUID.randomUUID()), new NumeroVisite("V-" + UUID.randomUUID().toString().substring(0, 8))),
                new Mouvement(new UniteRef(unite), LocalDateTime.parse(admission), NatureMouvement.ADMISSION));
        sejours().ajouter(sejour);
        return sejour;
    }

    private void specialite(Sejour sejour, String code) {
        sejour.completerContexte(new ContexteClinique(Optional.empty(), Optional.of(new CodeSource("ADT", code)), Optional.empty(),
                Optional.empty()));
        sejours().mettreAJour(sejour);
    }
}
