package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienModifieEntreTemps;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddDejaDefinie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DejaSousSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HorsSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat des ports de la pharmacie, exécuté contre la doublure et contre Spring Data JPA / SQL sur PostgreSQL réel (LSP,
 * ADR 0009) : historique en ajout seul et verrou optimiste (ADR 0041), lecture paginée à une date de référence.
 */
public interface AntimicrobienRepositoryContrat {

    LocalDate FUTUR = LocalDate.parse("2099-01-01");

    AntimicrobienRepository antimicrobiens();

    AntimicrobienLecture lecture();

    private Antimicrobien enregistre(String code) {
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), code);
        antimicrobiens().ajouter(antimicrobien);
        return antimicrobiens().parId(antimicrobien.locataire(), antimicrobien.id()).orElseThrow();
    }

    @Test
    default void doitRelireUnAntimicrobienEtSonHistoriqueDansSonTenantSeulement() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "PIP-TAZO");
        antimicrobiens().ajouter(antimicrobien);

        // Act
        Optional<Antimicrobien> relu = antimicrobiens().parId(antimicrobien.locataire(), antimicrobien.id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antimicrobien);
        assertThat(antimicrobiens().parId(new LocataireId(UUID.randomUUID()), antimicrobien.id())).isEmpty();
    }

    @Test
    default void doitRetrouverUnAntimicrobienParSonCodeDansSonTenantSeulement() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "VANCO");
        antimicrobiens().ajouter(antimicrobien);

        // Act
        Optional<Antimicrobien> relu = antimicrobiens().parCode(antimicrobien.locataire(), new CodeAntimicrobien("VANCO"));

        // Assert
        assertThat(relu).get().extracting(Antimicrobien::id).isEqualTo(antimicrobien.id());
        assertThat(antimicrobiens().parCode(new LocataireId(UUID.randomUUID()), new CodeAntimicrobien("VANCO"))).isEmpty();
        assertThat(antimicrobiens().parCode(antimicrobien.locataire(), new CodeAntimicrobien("MERO"))).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(locataire, "MERO"));
        Antimicrobien doublon = AntimicrobienFabrique.antimicrobien(locataire, "MERO");

        // Act & Assert
        assertThatExceptionOfType(CodeAntimicrobienDejaUtilise.class).isThrownBy(() -> antimicrobiens().ajouter(doublon));
    }

    @Test
    default void doitAdmettreLeMemeCodeDansUnAutreTenant() {
        // Arrange
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "CEFTRI"));
        Antimicrobien voisin = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "CEFTRI");

        // Act
        antimicrobiens().ajouter(voisin);

        // Assert
        assertThat(antimicrobiens().parId(voisin.locataire(), voisin.id())).isPresent();
    }

    @Test
    default void doitRemplacerLaDescriptionEtAvancerLaVersion() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        lu.decrire(AntimicrobienFabrique.description("CFZ", "J01DB04"));

        // Act
        antimicrobiens().decrire(lu);

        // Assert
        Antimicrobien relu = antimicrobiens().parId(lu.locataire(), lu.id()).orElseThrow();
        assertThat(relu.description()).isEqualTo(lu.description());
        assertThat(relu.version()).isGreaterThan(lu.version());
        assertThat(relu.historique().ddd()).hasSize(3);
    }

    @Test
    default void doitAjouterUneDddSansToucherAuxPrecedentes() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        DddReference revision = AntimicrobienFabrique.ddd("IV", "3", FUTUR);

        // Act
        antimicrobiens().ajouterDdd(lu, revision);

        // Assert
        Antimicrobien relu = antimicrobiens().parId(lu.locataire(), lu.id()).orElseThrow();
        assertThat(relu.historique().ddd()).hasSize(4).contains(revision)
                .containsAll(lu.historique().ddd());
    }

    @Test
    default void doitRefuserUneDddDejaDefiniePourLaVoieEtLaDate() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        DddReference doublon = AntimicrobienFabrique.ddd("IV", "99", AntimicrobienFabrique.REVISION_2019);

        // Act & Assert
        assertThatExceptionOfType(DddDejaDefinie.class).isThrownBy(() -> antimicrobiens().ajouterDdd(lu, doublon));
    }

    @Test
    default void doitRefuserUneEcritureFondeeSurUneVersionDepassee() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        antimicrobiens().ajouterDdd(lu, AntimicrobienFabrique.ddd("IV", "3", FUTUR));
        DddReference autre = AntimicrobienFabrique.ddd("PO", "4", FUTUR);

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienModifieEntreTemps.class).isThrownBy(() -> antimicrobiens().ajouterDdd(lu, autre));
    }

    @Test
    default void doitTenirPourIntrouvableUnAntimicrobienAbsentALEcriture() {
        // Arrange
        Antimicrobien absent = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "ABSENT");

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> antimicrobiens().decrire(absent));
    }

    @Test
    default void doitClorePuisRouvrirUneSurveillanceEnGardantLesPeriodes() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        antimicrobiens().cloreSurveillance(lu, PeriodeSurveillance.ouverteLe(LocalDate.parse("2026-03-01")).closeLe(FUTUR));
        Antimicrobien relu = antimicrobiens().parId(lu.locataire(), lu.id()).orElseThrow();

        // Act
        antimicrobiens().ouvrirSurveillance(relu, PeriodeSurveillance.ouverteLe(FUTUR));

        // Assert
        assertThat(antimicrobiens().parId(lu.locataire(), lu.id()).orElseThrow().historique().surveillances()).containsExactly(
                new PeriodeSurveillance(LocalDate.parse("2024-01-01"), Optional.of(LocalDate.parse("2025-01-01"))),
                new PeriodeSurveillance(LocalDate.parse("2026-03-01"), Optional.of(FUTUR)), PeriodeSurveillance.ouverteLe(FUTUR));
    }

    @Test
    default void doitRefuserUneSecondePeriodeEnCours() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        PeriodeSurveillance seconde = PeriodeSurveillance.ouverteLe(FUTUR);

        // Act & Assert
        assertThatExceptionOfType(DejaSousSurveillance.class).isThrownBy(() -> antimicrobiens().ouvrirSurveillance(lu, seconde));
    }

    @Test
    default void doitRefuserDeCloreSansPeriodeEnCours() {
        // Arrange
        Antimicrobien sansSurveillance = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "AMIKA");
        antimicrobiens().ajouter(sansSurveillance);
        PeriodeSurveillance close = PeriodeSurveillance.ouverteLe(LocalDate.parse("2026-01-01")).closeLe(FUTUR);

        // Act & Assert
        assertThatExceptionOfType(HorsSurveillance.class)
                .isThrownBy(() -> antimicrobiens().cloreSurveillance(sansSurveillance, close));
    }

    @Test
    default void doitListerParCodeAvecLEtatALaDateDeReference() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(locataire, "VANCO"));
        antimicrobiens().ajouter(AntimicrobienFabrique.historise(locataire, "AMOX"));
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(locataire, "MERO"));
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "AAA"));

        // Act
        Page<AntimicrobienVue> page = lecture().lister(locataire, LocalDate.parse("2024-06-30"), new Pagination(1, 2));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).extracting(AntimicrobienVue::code).containsExactly("AMOX", "MERO");
        AntimicrobienVue amox = page.elements().getFirst();
        assertThat(amox.estSousSurveillance()).isTrue();
        assertThat(amox.classeAtc()).isEqualTo("J01CR");
        assertThat(amox.libelles()).containsEntry("en-CA", "Piperacillin-tazobactam");
        assertThat(amox.dddEnVigueur()).containsExactly(
                new DddVue("IV", new BigDecimal("14"), "G", AntimicrobienFabrique.REVISION_2019),
                new DddVue("PO", new BigDecimal("2"), "G", AntimicrobienFabrique.REVISION_2019));
        assertThat(amox.historiqueDdd()).extracting(DddVue::effetDu).containsExactly(AntimicrobienFabrique.REVISION_2019,
                AntimicrobienFabrique.REVISION_2026, AntimicrobienFabrique.REVISION_2019);
        assertThat(amox.surveillances()).containsExactly(
                new PeriodeSurveillanceVue(LocalDate.parse("2024-01-01"), Optional.of(LocalDate.parse("2025-01-01"))),
                new PeriodeSurveillanceVue(LocalDate.parse("2026-03-01"), Optional.empty()));
        assertThat(page.elements().get(1).dddEnVigueur()).isEmpty();
    }

    @Test
    default void doitListerUnePageAuDelaDeLaDerniereSansElement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        antimicrobiens().ajouter(AntimicrobienFabrique.antimicrobien(locataire, "VANCO"));

        // Act
        Page<AntimicrobienVue> page = lecture().lister(locataire, FUTUR, new Pagination(2, 10));

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(page.total()).isEqualTo(1);
    }
}
