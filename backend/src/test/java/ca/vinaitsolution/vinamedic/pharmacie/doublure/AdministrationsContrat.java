package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPublieeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ConsommationJourVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AdministrationId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeJours;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Contrat de l'historique des administrations (VM-04) et de ses lectures — écran et port publié {@link AdministrationsPatient}
 * lu par {@code consommation} et {@code suivi} —, exécuté sur la doublure et sur PostgreSQL réel (rôle applicatif, RLS).
 */
public interface AdministrationsContrat {

    PeriodeAdministrationsVue NOVEMBRE = new PeriodeAdministrationsVue(LocalDate.parse("2026-11-01"),
            LocalDate.parse("2026-11-30"));

    AntimicrobienRepository antimicrobiens();

    AdministrationRepository administrations();

    AdministrationLecture lectureAdministrations();

    AdministrationsPatient administrationsPatient();

    private Antimicrobien molecule(LocataireId locataire) {
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(locataire, "PIP-TAZO");
        antimicrobiens().ajouter(antimicrobien);
        return antimicrobien;
    }

    private Administration ajoutee(Administration.Faits faits, LocataireId locataire, String identifiant) {
        Administration ajout = AdministrationFabrique.ajout(faits, locataire, identifiant);
        administrations().ajouter(ajout);
        return ajout;
    }

    private static AdministrationId nouvel() {
        return new AdministrationId(UUID.randomUUID());
    }

    @Test
    default void doitRetrouverLAdministrationEnVigueurDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Administration ajout = ajoutee(AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()), molecule(locataire),
                AdministrationFabrique.MATIN), locataire, "EXE-1-1");

        // Act
        Optional<Administration> enVigueur = administrations().enVigueur(locataire, AdministrationFabrique.cle("EXE-1-1"));

        // Assert
        assertThat(enVigueur).contains(ajout);
        assertThat(administrations().enVigueur(new LocataireId(UUID.randomUUID()), AdministrationFabrique.cle("EXE-1-1")))
                .isEmpty();
        assertThat(administrations().enVigueur(locataire, new OrigineAdministration.CleSource("GESPHARX-AUTRE-SITE", "EXE-1-1")))
                .isEmpty();
    }

    @Test
    default void doitTenirLeRemplacementPourLaLigneEnVigueur() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antimicrobien antimicrobien = molecule(locataire);
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Administration ajout = ajoutee(AdministrationFabrique.faits(patient, antimicrobien, AdministrationFabrique.MATIN),
                locataire, "EXE-2-1");
        Administration remplacement = ajout.remplaceePar(nouvel(), "MSG-U", new Administration.Faits(patient,
                Optional.empty(), AdministrationFabrique.dose(antimicrobien, "2.25"), AdministrationFabrique.MATIN,
                ajout.faits().prescription()), AdministrationFabrique.RECUE_LE);
        administrations().ajouter(remplacement);

        // Act
        Optional<Administration> enVigueur = administrations().enVigueur(locataire, AdministrationFabrique.cle("EXE-2-1"));

        // Assert
        assertThat(enVigueur).contains(remplacement);
    }

    @Test
    default void doitNeRienTenirEnVigueurApresUneAnnulation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Administration ajout = ajoutee(AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()), molecule(locataire),
                AdministrationFabrique.MATIN), locataire, "EXE-3-1");
        administrations().ajouter(ajout.annuleePar(nouvel(), "MSG-D", AdministrationFabrique.RECUE_LE));

        // Act
        Optional<Administration> enVigueur = administrations().enVigueur(locataire, AdministrationFabrique.cle("EXE-3-1"));

        // Assert
        assertThat(enVigueur).isEmpty();
    }

    @Test
    default void doitRefuserDeClore2FoisLaMemeAdministration() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Administration ajout = ajoutee(AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()), molecule(locataire),
                AdministrationFabrique.MATIN), locataire, "EXE-4-1");
        administrations().ajouter(ajout.annuleePar(nouvel(), "MSG-D1", AdministrationFabrique.RECUE_LE));
        Administration seconde = ajout.annuleePar(nouvel(), "MSG-D2", AdministrationFabrique.RECUE_LE);

        // Act & Assert
        assertThatThrownBy(() -> administrations().ajouter(seconde)).isInstanceOf(ReceptionConcurrente.class);
    }

    @Test
    default void doitRefuserUnSecondAjoutDeLaMemeAdministrationMemeAnnulee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Administration.Faits faits = AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()), molecule(locataire),
                AdministrationFabrique.MATIN);
        Administration ajout = ajoutee(faits, locataire, "EXE-4-2");
        administrations().ajouter(ajout.annuleePar(nouvel(), "MSG-D", AdministrationFabrique.RECUE_LE));
        Administration resurrection = AdministrationFabrique.ajout(faits, locataire, "EXE-4-2");

        // Act & Assert
        assertThatThrownBy(() -> administrations().ajouter(resurrection)).isInstanceOf(ReceptionConcurrente.class);
    }

    @Test
    default void doitSavoirQuUneAdministrationAnnuleeADejaEteRecue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Administration ajout = ajoutee(AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()), molecule(locataire),
                AdministrationFabrique.MATIN), locataire, "EXE-4-3");
        administrations().ajouter(ajout.annuleePar(nouvel(), "MSG-D", AdministrationFabrique.RECUE_LE));

        // Act
        boolean estDejaRecue = administrations().estDejaRecue(locataire, AdministrationFabrique.cle("EXE-4-3"));

        // Assert
        assertThat(estDejaRecue).isTrue();
        assertThat(administrations().estDejaRecue(locataire, AdministrationFabrique.cle("EXE-JAMAIS"))).isFalse();
    }

    @Test
    default void doitDistinguerDeuxSitesAuxNumerosDOrdreQuiSeRecouvrent() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Administration.Faits faits = AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()), molecule(locataire),
                AdministrationFabrique.MATIN);
        ajoutee(faits, locataire, "EXE-5-0");
        Administration autreSite = Administration.recue(new Administration.Identite(nouvel(), locataire),
                new OrigineAdministration(new OrigineAdministration.CleSource("GESPHARX-SEPT-ILES", "EXE-5-0"),
                        AdministrationFabrique.SYSTEME, "MSG-SI"), faits, AdministrationFabrique.RECUE_LE);

        // Act
        administrations().ajouter(autreSite);

        // Assert
        assertThat(administrations().enVigueur(locataire, autreSite.origine().cle())).contains(autreSite);
        assertThat(administrations().enVigueur(locataire, AdministrationFabrique.cle("EXE-5-0"))).isPresent();
    }

    @Test
    default void doitListerLesAdministrationsDeLUsagerLaPlusRecenteDAbordAvecLeurEtat() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antimicrobien antimicrobien = molecule(locataire);
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Administration matin = ajoutee(AdministrationFabrique.faits(patient, antimicrobien, AdministrationFabrique.MATIN),
                locataire, "EXE-5-1");
        Administration midi = ajoutee(AdministrationFabrique.faits(patient, antimicrobien,
                AdministrationFabrique.MATIN.plusHours(4)), locataire, "EXE-5-2");
        Administration soir = ajoutee(AdministrationFabrique.faits(patient, antimicrobien,
                AdministrationFabrique.MATIN.plusHours(8)), locataire, "EXE-5-3");
        Administration remplacement = midi.remplaceePar(nouvel(), "MSG-U", AdministrationFabrique.faits(patient, antimicrobien,
                AdministrationFabrique.MATIN.plusHours(5)), AdministrationFabrique.RECUE_LE);
        administrations().ajouter(remplacement);
        administrations().ajouter(soir.annuleePar(nouvel(), "MSG-D", AdministrationFabrique.RECUE_LE));
        ajoutee(AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()), antimicrobien, AdministrationFabrique.MATIN),
                locataire, "EXE-AUTRE");

        // Act
        Page<AdministrationVue> page = lectureAdministrations().duPatient(locataire, patient, PeriodeJours.TOUTE,
                new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(4);
        assertThat(page.elements()).extracting(AdministrationVue::id, AdministrationVue::etat).containsExactly(
                org.assertj.core.groups.Tuple.tuple(soir.id().valeur(), "ANNULEE"),
                org.assertj.core.groups.Tuple.tuple(remplacement.id().valeur(), "EN_VIGUEUR"),
                org.assertj.core.groups.Tuple.tuple(midi.id().valeur(), "REMPLACEE"),
                org.assertj.core.groups.Tuple.tuple(matin.id().valeur(), "EN_VIGUEUR"));
        AdministrationVue premiere = page.elements().getLast();
        assertThat(premiere.molecule()).isEqualTo(new AdministrationVue.Molecule(antimicrobien.id().valeur(), "PIP-TAZO",
                "PIP-TAZO", Map.of("fr-CA", "Pipéracilline-tazobactam", "en-CA", "Piperacillin-tazobactam")));
        assertThat(premiere).extracting(AdministrationVue::quantite, AdministrationVue::unite, AdministrationVue::voie,
                AdministrationVue::administreeLe, AdministrationVue::jour, AdministrationVue::frequence,
                AdministrationVue::ordonnanceSource, AdministrationVue::identifiantSource, AdministrationVue::sejourId,
                AdministrationVue::recueLe).containsExactly(new BigDecimal("4.5"), "G", "IV", AdministrationFabrique.MATIN,
                LocalDate.parse("2026-11-27"), Optional.of("Q8H"), Optional.of("ORD-77"), "EXE-5-1",
                matin.faits().sejour().map(sejour -> sejour.valeur()), AdministrationFabrique.RECUE_LE);
    }

    @Test
    default void doitFiltrerParJoursInclusEtPaginer() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antimicrobien antimicrobien = molecule(locataire);
        PatientRef patient = new PatientRef(UUID.randomUUID());
        LocalDateTime premierJour = LocalDateTime.parse("2026-11-25T23:59");
        ajoutee(AdministrationFabrique.faits(patient, antimicrobien, premierJour), locataire, "EXE-6-0");
        ajoutee(AdministrationFabrique.faits(patient, antimicrobien, premierJour.plusDays(1)), locataire, "EXE-6-1");
        ajoutee(AdministrationFabrique.faits(patient, antimicrobien, premierJour.plusDays(2)), locataire, "EXE-6-2");
        ajoutee(AdministrationFabrique.faits(patient, antimicrobien, premierJour.plusDays(3)), locataire, "EXE-6-3");
        PeriodeJours periode = new PeriodeJours(Optional.of(LocalDate.parse("2026-11-26")),
                Optional.of(LocalDate.parse("2026-11-28")));

        // Act
        Page<AdministrationVue> page = lectureAdministrations().duPatient(locataire, patient, periode, new Pagination(2, 2));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).extracting(AdministrationVue::jour).containsExactly(LocalDate.parse("2026-11-26"));
    }

    @Test
    default void doitPublierLesSeulesAdministrationsEnVigueurDansLOrdreChronologique() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antimicrobien antimicrobien = molecule(locataire);
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Administration soir = ajoutee(AdministrationFabrique.faits(patient, antimicrobien,
                AdministrationFabrique.MATIN.plusHours(8)), locataire, "EXE-7-2");
        Administration matin = ajoutee(AdministrationFabrique.faits(patient, antimicrobien, AdministrationFabrique.MATIN),
                locataire, "EXE-7-1");
        Administration annulee = ajoutee(AdministrationFabrique.faits(patient, antimicrobien,
                AdministrationFabrique.MATIN.plusHours(4)), locataire, "EXE-7-3");
        administrations().ajouter(annulee.annuleePar(nouvel(), "MSG-D", AdministrationFabrique.RECUE_LE));

        // Act
        Page<AdministrationPublieeVue> page = administrationsPatient().enVigueur(locataire, patient.valeur().toString(),
                NOVEMBRE, new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(AdministrationPublieeVue::id).containsExactly(matin.id().valeur(),
                soir.id().valeur());
        assertThat(page.elements().getFirst()).isEqualTo(new AdministrationPublieeVue(matin.id().valeur(),
                matin.faits().sejour().map(sejour -> sejour.valeur()), "PIP-TAZO", new BigDecimal("4.5"), "G", "IV",
                AdministrationFabrique.MATIN, LocalDate.parse("2026-11-27"), Optional.of("Q8H")));
    }

    @Test
    default void doitAgregerLaConsommationAuJourPresParMoleculeVoieEtUnite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antimicrobien antimicrobien = molecule(locataire);
        PatientRef patient = new PatientRef(UUID.randomUUID());
        ajoutee(AdministrationFabrique.faits(patient, antimicrobien, AdministrationFabrique.MATIN), locataire, "EXE-8-1");
        ajoutee(AdministrationFabrique.faits(patient, antimicrobien, AdministrationFabrique.MATIN.plusHours(8)), locataire,
                "EXE-8-2");
        ajoutee(AdministrationFabrique.faits(patient, antimicrobien, AdministrationFabrique.MATIN.plusDays(1)), locataire,
                "EXE-8-3");

        // Act
        Page<ConsommationJourVue> page = administrationsPatient().parJour(locataire, patient.valeur().toString(), NOVEMBRE,
                new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).containsExactly(
                new ConsommationJourVue(LocalDate.parse("2026-11-27"), "PIP-TAZO", "IV", "G", new BigDecimal("9"), 2),
                new ConsommationJourVue(LocalDate.parse("2026-11-28"), "PIP-TAZO", "IV", "G", new BigDecimal("4.5"), 1));
    }

    @Test
    default void doitTenirPourAucunUnUsagerMalFormeOuDUnAutreTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        ajoutee(AdministrationFabrique.faits(patient, molecule(locataire), AdministrationFabrique.MATIN), locataire, "EXE-9-1");
        Pagination pagination = new Pagination(1, 20);

        // Act
        long autreTenant = administrationsPatient().enVigueur(new LocataireId(UUID.randomUUID()), patient.valeur().toString(),
                NOVEMBRE, pagination).total();

        // Assert
        assertThat(autreTenant).isZero();
        assertThat(administrationsPatient().enVigueur(locataire, "pas-un-uuid", NOVEMBRE, pagination).elements()).isEmpty();
        assertThat(administrationsPatient().parJour(locataire, null, NOVEMBRE, pagination).total()).isZero();
    }
}
