package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammePublieVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PeriodePrelevementVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreIsolatsVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.HistoriqueTropVolumineux;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.AntibiogrammeId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique.PRELEVEMENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Contrat des ports de la microbiologie (VM-05, CA-3, CA-8), exécuté contre la doublure en mémoire et contre les adaptateurs
 * PostgreSQL : même comportement observable, erreurs comprises (LSP).
 */
public interface AntibiogrammesContrat {

    PeriodePrelevementVue NOVEMBRE = new PeriodePrelevementVue(LocalDateTime.parse("2026-11-01T00:00"),
            LocalDateTime.parse("2026-12-01T00:00"));

    AntibiogrammeRepository antibiogrammes();

    AntibiogrammeLecture lecture();

    HistoriqueAntibiogrammes historique();

    @Test
    default void doitRelireLAntibiogrammeAjouteAvecSesVersions() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antibiogramme antibiogramme = AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT);
        antibiogrammes().ajouter(antibiogramme);
        antibiogramme.reviser(AntibiogrammeFabrique.reception(StatutAntibiogramme.FINAL, AntibiogrammeFabrique.constats(PRELEVEMENT,
                AntibiogrammeFabrique.sensibilite("PIP-TAZO", Interpretation.R), AntibiogrammeFabrique.sensibilite("VANCO",
                        Interpretation.S))));
        antibiogrammes().ajouterVersion(antibiogramme);

        // Act
        Optional<Antibiogramme> relu = antibiogrammes().parIsolat(locataire, antibiogramme.rattachement().resultat(),
                new NumeroIsolat("1"));

        // Assert
        assertThat(relu).hasValueSatisfying(lu -> {
            assertThat(lu.id()).isEqualTo(antibiogramme.id());
            assertThat(lu.rattachement()).isEqualTo(antibiogramme.rattachement());
            assertThat(lu.versions()).isEqualTo(antibiogramme.versions());
        });
    }

    @Test
    default void doitTenirPourAbsentLAntibiogrammeDUnAutreTenant() {
        // Arrange
        Antibiogramme antibiogramme = AntibiogrammeFabrique.antibiogramme(new LocataireId(UUID.randomUUID()), UUID.randomUUID(),
                PRELEVEMENT);
        antibiogrammes().ajouter(antibiogramme);

        // Act
        Optional<Antibiogramme> relu = antibiogrammes().parIsolat(new LocataireId(UUID.randomUUID()),
                antibiogramme.rattachement().resultat(), antibiogramme.rattachement().isolat());

        // Assert
        assertThat(relu).isEmpty();
    }

    @Test
    default void doitRefuserDeuxFoisLeMemeIsolat() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antibiogramme premier = AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT);
        antibiogrammes().ajouter(premier);
        Antibiogramme doublon = new Antibiogramme(new AntibiogrammeId(
                UUID.randomUUID()), locataire, premier.rattachement(), premier.versions());

        // Act & Assert
        assertThatExceptionOfType(ReceptionConcurrente.class).isThrownBy(() -> antibiogrammes().ajouter(doublon));
    }

    @Test
    default void doitRefuserUneVersionAjouteeDeuxFois() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antibiogramme antibiogramme = AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT);
        antibiogrammes().ajouter(antibiogramme);
        Antibiogramme concurrent = antibiogrammes().parIsolat(locataire, antibiogramme.rattachement().resultat(),
                antibiogramme.rattachement().isolat()).orElseThrow();
        antibiogramme.reviser(AntibiogrammeFabrique.reception(StatutAntibiogramme.FINAL, antibiogramme.courante().constats()));
        concurrent.reviser(AntibiogrammeFabrique.reception(StatutAntibiogramme.CORRIGE, antibiogramme.courante().constats()));
        antibiogrammes().ajouterVersion(antibiogramme);

        // Act & Assert
        assertThatExceptionOfType(ReceptionConcurrente.class).isThrownBy(() -> antibiogrammes().ajouterVersion(concurrent));
    }

    @Test
    default void doitPaginerLesAntibiogrammesDeLUsagerDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID patient = UUID.randomUUID();
        Antibiogramme antibiogramme = AntibiogrammeFabrique.antibiogramme(locataire, patient, PRELEVEMENT);
        antibiogrammes().ajouter(antibiogramme);
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT));
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(new LocataireId(UUID.randomUUID()), patient, PRELEVEMENT));

        // Act
        Page<AntibiogrammeVue> page = lecture().duPatient(locataire, new PatientRef(patient), new Pagination(1, 20));

        // Assert
        assertThat(page.total()).isEqualTo(1);
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.id()).isEqualTo(antibiogramme.id().valeur());
            assertThat(vue.resultat()).isEqualTo(antibiogramme.rattachement().resultat().valeur());
            assertThat(vue.identifiantSource()).isEqualTo("L-1");
            assertThat(vue.numeroIsolat()).isEqualTo("1");
            assertThat(vue.versions()).singleElement().isEqualTo(new AntibiogrammeVue.VersionVue(1, "PRELIMINAIRE",
                    AntibiogrammeFabrique.ORGANISME, AntibiogrammeFabrique.SPECIMEN, Optional.empty(), PRELEVEMENT,
                    AntibiogrammeFabrique.RECU_LE, List.of(new AntibiogrammeVue.SensibiliteVue("PIP-TAZO", "S",
                    Optional.of("<=0.5"), Optional.of("mg/L"), Optional.of("CMI")))));
        });
    }

    @Test
    default void doitRendreUnePageVideAuDelaDuTotal() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID patient = UUID.randomUUID();
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, patient, PRELEVEMENT));

        // Act
        Page<AntibiogrammeVue> page = lecture().duPatient(locataire, new PatientRef(patient), new Pagination(2, 20));

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(page.total()).isEqualTo(1);
    }

    @Test
    default void doitPublierLaVersionCouranteDesAntibiogrammesDeLUsagerPrelevesDansLaPeriode() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID patient = UUID.randomUUID();
        Antibiogramme antibiogramme = AntibiogrammeFabrique.antibiogramme(locataire, patient, PRELEVEMENT);
        antibiogrammes().ajouter(antibiogramme);
        antibiogramme.reviser(AntibiogrammeFabrique.reception(StatutAntibiogramme.FINAL, AntibiogrammeFabrique.constats(PRELEVEMENT,
                AntibiogrammeFabrique.sensibilite("PIP-TAZO", Interpretation.R))));
        antibiogrammes().ajouterVersion(antibiogramme);
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, patient, LocalDateTime.parse("2026-10-31T23:59")));

        // Act
        List<AntibiogrammePublieVue> publies = historique().duPatient(locataire, patient.toString(), NOVEMBRE, 10);

        // Assert
        assertThat(publies).singleElement().isEqualTo(new AntibiogrammePublieVue(antibiogramme.id().valeur(),
                antibiogramme.rattachement().resultat().valeur(), patient, Optional.empty(), AntibiogrammeFabrique.INSTALLATION,
                AntibiogrammeFabrique.ORGANISME, AntibiogrammeFabrique.SPECIMEN, "FINAL", 2, PRELEVEMENT,
                List.of(new AntibiogrammeVue.SensibiliteVue("PIP-TAZO", "R", Optional.of("<=0.5"), Optional.of("mg/L"),
                        Optional.of("CMI")))));
    }

    @Test
    default void doitTenirUnUsagerMalFormePourSansAntibiogramme() {
        // Act
        List<AntibiogrammePublieVue> publies = historique().duPatient(new LocataireId(UUID.randomUUID()), "pas-un-uuid", NOVEMBRE,
                10);

        // Assert
        assertThat(publies).isEmpty();
    }

    @Test
    default void doitFiltrerLesIsolatsTestesParPerimetreParOrdreDePrelevement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antibiogramme premier = AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT);
        Antibiogramme second = AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT.plusHours(1));
        antibiogrammes().ajouter(premier);
        antibiogrammes().ajouter(second);
        PerimetreIsolatsVue perimetre = new PerimetreIsolatsVue(NOVEMBRE,
                Optional.of(AntibiogrammeFabrique.INSTALLATION.toString()), Optional.of(AntibiogrammeFabrique.SPECIMEN.toString()));

        // Act
        List<AntibiogrammePublieVue> publies = historique().isolatsTestes(locataire, perimetre, 2);

        // Assert
        assertThat(publies).extracting(AntibiogrammePublieVue::antibiogramme).containsExactly(premier.id().valeur(),
                second.id().valeur());
    }

    @Test
    default void doitExclureLesIsolatsHorsDuPerimetre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT));
        PerimetreIsolatsVue autreSpecimen = new PerimetreIsolatsVue(NOVEMBRE, Optional.empty(),
                Optional.of(UUID.randomUUID().toString()));

        // Act
        List<AntibiogrammePublieVue> publies = historique().isolatsTestes(locataire, autreSpecimen, 10);

        // Assert
        assertThat(publies).isEmpty();
    }

    @Test
    default void doitTenirUnPerimetreMalFormePourVide() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT));
        PerimetreIsolatsVue malForme = new PerimetreIsolatsVue(NOVEMBRE, Optional.of("installation"), Optional.empty());

        // Act
        List<AntibiogrammePublieVue> publies = historique().isolatsTestes(locataire, malForme, 10);

        // Assert
        assertThat(publies).isEmpty();
    }

    @Test
    default void doitTenirUnSpecimenMalFormePourVide() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT));
        PerimetreIsolatsVue malForme = new PerimetreIsolatsVue(NOVEMBRE, Optional.empty(), Optional.of("specimen"));

        // Act
        List<AntibiogrammePublieVue> publies = historique().isolatsTestes(locataire, malForme, 10);

        // Assert
        assertThat(publies).isEmpty();
    }

    @Test
    default void doitPublierTousLesIsolatsDuTenantSansPerimetre() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT));
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(new LocataireId(UUID.randomUUID()), UUID.randomUUID(),
                PRELEVEMENT));

        // Act
        List<AntibiogrammePublieVue> publies = historique().isolatsTestes(locataire, new PerimetreIsolatsVue(NOVEMBRE,
                Optional.empty(), Optional.empty()), HistoriqueAntibiogrammes.LIMITE_MAXIMALE + 1);

        // Assert
        assertThat(publies).hasSize(1);
    }

    @Test
    default void doitRetrouverLesAntibiogrammesDUneOrigine() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID resultat = UUID.randomUUID();
        Antibiogramme deux = AntibiogrammeFabrique.isolat(locataire, new AntibiogrammeFabrique.Culture(UUID.randomUUID(), resultat), "2", AntibiogrammeFabrique.RECU_LE);
        Antibiogramme un = AntibiogrammeFabrique.isolat(locataire, new AntibiogrammeFabrique.Culture(UUID.randomUUID(), resultat), "1", AntibiogrammeFabrique.RECU_LE);
        antibiogrammes().ajouter(deux);
        antibiogrammes().ajouter(un);

        // Act
        List<Antibiogramme> lus = antibiogrammes().parOrigine(locataire, un.rattachement().origine());

        // Assert
        assertThat(lus).extracting(Antibiogramme::id).containsExactly(un.id(), deux.id());
        assertThat(antibiogrammes().parOrigine(new LocataireId(UUID.randomUUID()), un.rattachement().origine())).isEmpty();
    }

    @Test
    default void doitPaginerParCultureSansJamaisEnCouperUne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID patient = UUID.randomUUID();
        UUID recente = UUID.randomUUID();
        UUID ancienne = UUID.randomUUID();
        antibiogrammes().ajouter(AntibiogrammeFabrique.isolat(locataire, new AntibiogrammeFabrique.Culture(patient, recente), "1", AntibiogrammeFabrique.RECU_LE));
        antibiogrammes().ajouter(AntibiogrammeFabrique.isolat(locataire, new AntibiogrammeFabrique.Culture(patient, recente), "2", AntibiogrammeFabrique.RECU_LE));
        antibiogrammes().ajouter(AntibiogrammeFabrique.isolat(locataire, new AntibiogrammeFabrique.Culture(patient, ancienne), "1",
                AntibiogrammeFabrique.RECU_LE.minusSeconds(3600)));

        // Act
        Page<AntibiogrammeVue> page = lecture().duPatient(locataire, new PatientRef(patient), new Pagination(1, 1));

        // Assert
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.elements()).extracting(AntibiogrammeVue::resultat, AntibiogrammeVue::numeroIsolat)
                .containsExactly(tuple(recente, "1"), tuple(recente, "2"));
    }

    @Test
    default void doitExclureDesIsolatsTestesUnIsolatRetire() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Antibiogramme antibiogramme = AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT);
        antibiogrammes().ajouter(antibiogramme);
        antibiogramme.retirer(AntibiogrammeFabrique.RECU_LE);
        antibiogrammes().ajouterVersion(antibiogramme);

        // Act
        List<AntibiogrammePublieVue> publies = historique().isolatsTestes(locataire, new PerimetreIsolatsVue(NOVEMBRE,
                Optional.empty(), Optional.empty()), 10);

        // Assert
        assertThat(publies).isEmpty();
        assertThat(historique().duPatient(locataire, antibiogramme.rattachement().patient().valeur().toString(), NOVEMBRE, 10))
                .singleElement().satisfies(vue -> assertThat(vue.sensibilites()).isEmpty());
    }

    @Test
    default void doitRefuserExplicitementUneDemandeAuDelaDeLaLimite() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT));
        antibiogrammes().ajouter(AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT.plusHours(1)));
        PerimetreIsolatsVue tout = new PerimetreIsolatsVue(NOVEMBRE, Optional.empty(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(HistoriqueTropVolumineux.class).isThrownBy(() -> historique().isolatsTestes(locataire, tout, 1));
    }
}
