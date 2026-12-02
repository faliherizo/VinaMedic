package ca.vinaitsolution.vinamedic.laboratoire.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.EvenementsLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ComptesEvenementsVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Classement;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Port publié des événements (VM-16b) sur PostgreSQL réel : la toxine positive d'un usager compte une fois sur tout le tenant. */
class EvenementsLaboratoireAdaptateurTest extends IntegrationPostgres {

    private static final ValeurRef TOXINE = new ValeurRef(UUID.randomUUID());

    @Autowired
    private ResultatRepository resultats;

    @Autowired
    private EvenementsLaboratoire evenements;

    private void recevoir(LocataireId locataire, PatientRef patient, String prelevement) {
        resultats.ajouter(Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire, new Resultat.Rattachement(patient,
                new OrigineResultat("SIL-P", "L-" + UUID.randomUUID())), new VersionResultat(StatutResultat.FINAL, Optional.empty(),
                new VersionResultat.Constats(LaboratoireFabrique.HEMOCULTURE, LocalDateTime.parse(prelevement), List.of(), List.of(),
                        new Classement(false, Optional.empty(), List.of(TOXINE))), Instant.parse("2026-11-20T13:00:00Z"))));
    }

    @Test
    void doitCompterLePremierEvenementDeLUsagerSurToutLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        recevoir(locataire, patient, "2026-11-03T08:00");
        recevoir(locataire, patient, "2026-11-10T08:00");

        // Act
        ComptesEvenementsVue comptes = evenements.compter(locataire, LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"),
                new EvenementsLaboratoire.Criteres(Set.of(TOXINE.valeur().toString()), Set.of(), Set.of()));

        // Assert
        assertThat(comptes).isEqualTo(new ComptesEvenementsVue(List.of(new ComptesEvenementsVue.Compte(TOXINE.valeur().toString(), 1)),
                false));
    }
}
