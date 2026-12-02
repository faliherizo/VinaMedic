package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LectureEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.LotEvenementsVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Classement;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat de la lecture des événements positifs (VM-16b, ADR 0059), exécuté contre la doublure en mémoire et contre l'adaptateur
 * PostgreSQL : version courante seulement, fenêtre {@code [debut, fin[} sur le prélèvement, analyses demandées, tenant exact,
 * limite marquée plutôt que tronquée en silence (LSP).
 */
public interface LectureEvenementsContrat {

    LocalDateTime PRELEVEMENT = LocalDateTime.parse("2026-11-03T08:15");
    LectureEvenements.Fenetre NOVEMBRE = new LectureEvenements.Fenetre(LocalDateTime.parse("2026-11-01T00:00"),
            LocalDateTime.parse("2026-12-01T00:00"));
    ValeurRef TOXINE = new ValeurRef(UUID.fromString("5e160000-0000-4000-8000-0000000000a1"));
    ValeurRef ANTIGENE = new ValeurRef(UUID.fromString("5e160000-0000-4000-8000-0000000000a2"));

    ResultatRepository resultats();

    LectureEvenements port();

    @Test
    default void doitRendreLesAnalysesDemandeesDeLaVersionCouranteAvecUsagerSejourEtPrelevement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        SejourRef sejour = new SejourRef(UUID.randomUUID());
        recevoir(locataire, patient, version(Optional.of(sejour), PRELEVEMENT, List.of(TOXINE, ANTIGENE)));

        // Act
        LotEvenementsVue lot = port().lire(locataire, NOVEMBRE, Set.of(TOXINE.valeur()), 10);

        // Assert
        assertThat(lot.depasse()).isFalse();
        assertThat(lot.elements()).extracting(LotEvenementsVue.Evenement::patient, LotEvenementsVue.Evenement::sejour,
                LotEvenementsVue.Evenement::analyse, LotEvenementsVue.Evenement::preleveLe)
                .containsExactly(tuple(patient.valeur(), Optional.of(sejour.valeur()), TOXINE.valeur(), PRELEVEMENT));
    }

    @Test
    default void doitIgnorerUnEvenementRetireParLaVersionCourante() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Resultat corrige = recevoir(locataire, patient, version(Optional.empty(), PRELEVEMENT, List.of(TOXINE)));
        corrige.reviser(patient, new VersionResultat(StatutResultat.CORRIGE, Optional.empty(), constats(PRELEVEMENT, List.of()),
                Instant.parse("2026-11-05T13:00:00Z")));
        resultats().mettreAJour(corrige);

        // Act
        LotEvenementsVue lot = port().lire(locataire, NOVEMBRE, Set.of(TOXINE.valeur()), 10);

        // Assert
        assertThat(lot.elements()).isEmpty();
    }

    @Test
    default void doitTenirLaFenetreSurLePrelevementEtLeTenantExact() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        recevoir(locataire, patient, version(Optional.empty(), LocalDateTime.parse("2026-10-31T23:59"), List.of(TOXINE)));
        recevoir(locataire, patient, version(Optional.empty(), LocalDateTime.parse("2026-12-01T00:00"), List.of(TOXINE)));
        recevoir(new LocataireId(UUID.randomUUID()), patient, version(Optional.empty(), PRELEVEMENT, List.of(TOXINE)));
        recevoir(locataire, patient, version(Optional.empty(), LocalDateTime.parse("2026-11-01T00:00"), List.of(TOXINE)));

        // Act
        LotEvenementsVue lot = port().lire(locataire, NOVEMBRE, Set.of(TOXINE.valeur()), 10);

        // Assert
        assertThat(lot.elements()).extracting(LotEvenementsVue.Evenement::preleveLe)
                .containsExactly(LocalDateTime.parse("2026-11-01T00:00"));
    }

    @Test
    default void doitMarquerLeLotDepasseAuDelaDeLaLimite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        recevoir(locataire, new PatientRef(UUID.randomUUID()), version(Optional.empty(), PRELEVEMENT, List.of(TOXINE)));
        recevoir(locataire, new PatientRef(UUID.randomUUID()), version(Optional.empty(), PRELEVEMENT.plusHours(1), List.of(TOXINE)));

        // Act
        LotEvenementsVue lot = port().lire(locataire, NOVEMBRE, Set.of(TOXINE.valeur()), 1);

        // Assert
        assertThat(lot.depasse()).isTrue();
        assertThat(lot.elements()).extracting(LotEvenementsVue.Evenement::preleveLe).containsExactly(PRELEVEMENT);
    }

    @Test
    default void doitNeRienRendreSansEvenementDemande() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        recevoir(locataire, new PatientRef(UUID.randomUUID()), version(Optional.empty(), PRELEVEMENT, List.of(ANTIGENE)));
        recevoir(locataire, new PatientRef(UUID.randomUUID()), version(Optional.empty(), PRELEVEMENT, List.of()));

        // Act
        LotEvenementsVue lot = port().lire(locataire, NOVEMBRE, Set.of(TOXINE.valeur()), 10);

        // Assert
        assertThat(lot.elements()).isEmpty();
    }

    private Resultat recevoir(LocataireId locataire, PatientRef patient, VersionResultat premiere) {
        Resultat resultat = Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire, new Resultat.Rattachement(patient,
                new OrigineResultat("SIL-P", "L-" + UUID.randomUUID())), premiere);
        resultats().ajouter(resultat);
        return resultat;
    }

    private static VersionResultat version(Optional<SejourRef> sejour, LocalDateTime prelevement, List<ValeurRef> evenements) {
        return new VersionResultat(StatutResultat.FINAL, sejour, constats(prelevement, evenements), Instant.parse("2026-11-04T13:00:00Z"));
    }

    private static VersionResultat.Constats constats(LocalDateTime prelevement, List<ValeurRef> evenements) {
        return new VersionResultat.Constats(LaboratoireFabrique.HEMOCULTURE, prelevement, List.of(), List.of(),
                new Classement(false, Optional.empty(), evenements));
    }
}
