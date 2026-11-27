package ca.vinaitsolution.vinamedic.parcours.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresenceSejours;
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
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Patients-jours (ST-03 bis, règle 4, CA-3) sur PostgreSQL réel : jour d'admission compté, jour de sortie non compté. */
class PresenceSejoursAdaptateurTest extends IntegrationPostgres {

    private static final InstallationRef HULL = new InstallationRef(UUID.randomUUID());

    @Autowired
    private SejourRepository sejours;

    @Autowired
    private PresenceSejours presence;

    @Test
    void doitCompterLesPatientsJoursDeLInstallationSurLaPeriode() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        sejour(locataire, HULL, LocalDateTime.parse("2026-03-10T09:00"), LocalDateTime.parse("2026-03-13T07:00"));
        sejour(locataire, HULL, LocalDateTime.parse("2026-02-27T10:00"), LocalDateTime.parse("2026-03-02T10:00"));
        sejour(locataire, HULL, LocalDateTime.parse("2026-03-30T22:00"), null);
        sejour(locataire, HULL, LocalDateTime.parse("2026-02-01T10:00"), LocalDateTime.parse("2026-02-10T10:00"));
        sejour(locataire, new InstallationRef(UUID.randomUUID()), LocalDateTime.parse("2026-03-10T09:00"), null);

        // Act
        long patientsJours = presence.patientsJours(locataire, HULL.valeur().toString(), LocalDate.parse("2026-03-01"),
                LocalDate.parse("2026-03-31"));

        // Assert
        assertThat(patientsJours).isEqualTo(3 + 1 + 2);
        assertThat(presence.patientsJours(new LocataireId(UUID.randomUUID()), HULL.valeur().toString(), LocalDate.parse("2026-03-01"),
                LocalDate.parse("2026-03-31"))).isZero();
    }

    private void sejour(LocataireId locataire, InstallationRef installation, LocalDateTime admission, LocalDateTime sortie) {
        Sejour sejour = Sejour.admettre(new SejourId(UUID.randomUUID()), locataire, new ContexteSejour(new PatientRef(UUID.randomUUID()),
                installation, new NumeroVisite("V-" + UUID.randomUUID().toString().substring(0, 8))),
                new Mouvement(new UniteRef(UUID.randomUUID()), admission, NatureMouvement.ADMISSION));
        sejours.ajouter(sejour);
        if (sortie != null) {
            sejour.sortir(sortie);
            sejours.mettreAJour(sejour);
        }
    }
}
