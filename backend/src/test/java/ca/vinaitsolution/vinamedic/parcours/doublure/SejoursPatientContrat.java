package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursPatient;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourPublieVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat du port publié des séjours de la ligne du temps (VM-08), exécuté contre la doublure et contre l'adaptateur JPA :
 * chevauchement de jours civils (jour de sortie compté), sortie effective seulement, tenant et usager exacts (LSP).
 */
public interface SejoursPatientContrat {

    LocalDate DU = LocalDate.parse("2026-11-10");
    LocalDate AU = LocalDate.parse("2026-11-20");

    SejourRepository sejours();

    SejoursPatient port();

    @Test
    default void doitRendreLesSejoursQuiChevauchentLaFenetreParAdmission() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID patient = UUID.randomUUID();
        Sejour enCours = admettre(locataire, patient, "2026-11-15T09:00");
        Sejour sortiLePremierJour = admettre(locataire, patient, "2026-11-01T09:00");
        sortiLePremierJour.sortir(LocalDateTime.parse("2026-11-10T07:00"));
        sejours().mettreAJour(sortiLePremierJour);
        Sejour sortiAvant = admettre(locataire, patient, "2026-10-01T09:00");
        sortiAvant.sortir(LocalDateTime.parse("2026-11-09T23:59"));
        sejours().mettreAJour(sortiAvant);
        admettre(locataire, patient, "2026-11-21T00:00");

        // Act
        List<SejourPublieVue> lus = port().chevauchant(locataire, patient.toString(), DU, AU);

        // Assert
        assertThat(lus).extracting(SejourPublieVue::id, SejourPublieVue::admisLe, SejourPublieVue::sortiLe).containsExactly(
                tuple(sortiLePremierJour.id().valeur(), LocalDateTime.parse("2026-11-01T09:00"),
                        Optional.of(LocalDateTime.parse("2026-11-10T07:00"))),
                tuple(enCours.id().valeur(), LocalDateTime.parse("2026-11-15T09:00"), Optional.empty()));
        assertThat(lus.getLast().installationId()).isEqualTo(enCours.contexte().installation().valeur());
    }

    @Test
    default void doitTaireLeSejourDontLAdmissionEstAnnulee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID patient = UUID.randomUUID();
        Sejour annule = admettre(locataire, patient, "2026-11-15T09:00");
        annule.annuler(NatureMouvement.ADMISSION, LocalDateTime.parse("2026-11-15T10:00"));
        sejours().mettreAJour(annule);

        // Act
        List<SejourPublieVue> lus = port().chevauchant(locataire, patient.toString(), DU, AU);

        // Assert
        assertThat(lus).isEmpty();
    }

    @Test
    default void doitTaireLesSejoursDUnAutreTenantDUnAutreUsagerOuDUnUsagerMalForme() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID patient = UUID.randomUUID();
        admettre(locataire, patient, "2026-11-15T09:00");

        // Act
        List<SejourPublieVue> autreTenant = port().chevauchant(new LocataireId(UUID.randomUUID()), patient.toString(), DU, AU);

        // Assert
        assertThat(autreTenant).isEmpty();
        assertThat(port().chevauchant(locataire, UUID.randomUUID().toString(), DU, AU)).isEmpty();
        assertThat(port().chevauchant(locataire, "pas-un-uuid", DU, AU)).isEmpty();
        assertThat(port().chevauchant(locataire, null, DU, AU)).isEmpty();
    }

    private Sejour admettre(LocataireId locataire, UUID patient, String admission) {
        Sejour sejour = Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(new PatientRef(patient),
                new InstallationRef(UUID.randomUUID()), new NumeroVisite("V-" + admission.substring(0, 10))),
                new Mouvement(new UniteRef(UUID.randomUUID()), LocalDateTime.parse(admission), NatureMouvement.ADMISSION));
        sejours().ajouter(sejour);
        return sejour;
    }
}
