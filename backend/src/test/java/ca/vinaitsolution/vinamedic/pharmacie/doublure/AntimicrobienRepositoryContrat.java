package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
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
 * ADR 0009) : historique en ajout seul (ADR 0041), verrou optimiste commun — une écriture sur la version lue avance la version
 * de 1, sur une version dépassée elle est refusée en nommant l'auteur (ADR 0040) —, lecture paginée à une date de référence.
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

    /** Fait succéder la révision de l'antimicrobien lu (même description) et rend la version lue, comme un gestionnaire. */
    private static VersionAgregat reviser(Antimicrobien lu) {
        VersionAgregat versionLue = lu.revision().version();
        lu.decrire(lu.description(), AntimicrobienFabrique.modification(lu));
        return versionLue;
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
    default void doitRemplacerLaDescriptionEtAvancerLaVersionDeUnAuNomDeLAuteur() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        VersionAgregat versionLue = lu.revision().version();
        lu.decrire(AntimicrobienFabrique.description("CFZ", "J01DB04"), AntimicrobienFabrique.modification(lu));

        // Act
        antimicrobiens().decrire(lu, versionLue);

        // Assert
        Antimicrobien relu = antimicrobiens().parId(lu.locataire(), lu.id()).orElseThrow();
        assertThat(relu.description()).isEqualTo(lu.description());
        assertThat(relu.revision()).isEqualTo(new Revision(new VersionAgregat(1), Optional.of(AntimicrobienFabrique.AUTRE_AUTEUR),
                AntimicrobienFabrique.MODIFIE_LE));
        assertThat(relu.historique().ddd()).hasSize(3);
    }

    @Test
    default void doitAjouterUneDddSansToucherAuxPrecedentesEnAvancantLaVersion() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        DddReference revision = AntimicrobienFabrique.ddd("IV", "3", FUTUR);
        VersionAgregat versionLue = reviser(lu);

        // Act
        antimicrobiens().ajouterDdd(lu, versionLue, revision);

        // Assert
        Antimicrobien relu = antimicrobiens().parId(lu.locataire(), lu.id()).orElseThrow();
        assertThat(relu.historique().ddd()).hasSize(4).contains(revision).containsAll(lu.historique().ddd());
        assertThat(relu.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    default void doitRefuserUneDddDejaDefiniePourLaVoieEtLaDate() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        DddReference doublon = AntimicrobienFabrique.ddd("IV", "99", AntimicrobienFabrique.DDD_INITIALE);
        VersionAgregat versionLue = reviser(lu);

        // Act & Assert
        assertThatExceptionOfType(DddDejaDefinie.class).isThrownBy(() -> antimicrobiens().ajouterDdd(lu, versionLue, doublon));
    }

    @Test
    default void doitRefuserUneEcritureFondeeSurUneVersionDepasseeEnNommantLAuteurCourant() {
        // Arrange
        Antimicrobien premier = enregistre("CEFAZ");
        Antimicrobien second = antimicrobiens().parId(premier.locataire(), premier.id()).orElseThrow();
        antimicrobiens().ajouterDdd(premier, reviser(premier), AntimicrobienFabrique.ddd("IV", "3", FUTUR));
        VersionAgregat depassee = second.revision().version();
        second.decrire(second.description(), new Modification(depassee, AntimicrobienFabrique.AUTEUR,
                AntimicrobienFabrique.MODIFIE_LE));
        DddReference autre = AntimicrobienFabrique.ddd("PO", "4", FUTUR);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> antimicrobiens().ajouterDdd(second, depassee, autre))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains(AntimicrobienFabrique.AUTRE_AUTEUR.sujet()))
                .satisfies(refus -> assertThat(refus.modifieLe()).isEqualTo(AntimicrobienFabrique.MODIFIE_LE));
    }

    @Test
    default void doitTenirPourIntrouvableUnAntimicrobienAbsentALEcriture() {
        // Arrange
        Antimicrobien absent = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "ABSENT");
        VersionAgregat versionLue = reviser(absent);

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> antimicrobiens().decrire(absent, versionLue));
    }

    @Test
    default void doitClorePuisRouvrirUneSurveillanceEnGardantLesPeriodes() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        antimicrobiens().cloreSurveillance(lu, reviser(lu),
                PeriodeSurveillance.ouverteLe(AntimicrobienFabrique.SURVEILLANCE_EN_COURS).closeLe(FUTUR));
        Antimicrobien relu = antimicrobiens().parId(lu.locataire(), lu.id()).orElseThrow();
        VersionAgregat versionLue = reviser(relu);

        // Act
        antimicrobiens().ouvrirSurveillance(relu, versionLue, PeriodeSurveillance.ouverteLe(FUTUR));

        // Assert
        Antimicrobien apres = antimicrobiens().parId(lu.locataire(), lu.id()).orElseThrow();
        assertThat(apres.historique().surveillances()).containsExactly(
                new PeriodeSurveillance(AntimicrobienFabrique.SURVEILLANCE_CLOSE_DEBUT,
                        Optional.of(AntimicrobienFabrique.SURVEILLANCE_CLOSE_FIN)),
                new PeriodeSurveillance(AntimicrobienFabrique.SURVEILLANCE_EN_COURS, Optional.of(FUTUR)),
                PeriodeSurveillance.ouverteLe(FUTUR));
        assertThat(apres.revision().version()).isEqualTo(new VersionAgregat(2));
    }

    @Test
    default void doitRefuserUneSecondePeriodeEnCours() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        PeriodeSurveillance seconde = PeriodeSurveillance.ouverteLe(FUTUR);
        VersionAgregat versionLue = reviser(lu);

        // Act & Assert
        assertThatExceptionOfType(DejaSousSurveillance.class)
                .isThrownBy(() -> antimicrobiens().ouvrirSurveillance(lu, versionLue, seconde));
    }

    @Test
    default void doitRefuserDeCloreSansPeriodeEnCours() {
        // Arrange
        Antimicrobien sansSurveillance = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "AMIKA");
        antimicrobiens().ajouter(sansSurveillance);
        PeriodeSurveillance close = PeriodeSurveillance.ouverteLe(AntimicrobienFabrique.SURVEILLANCE_EN_COURS).closeLe(FUTUR);
        VersionAgregat versionLue = reviser(sansSurveillance);

        // Act & Assert
        assertThatExceptionOfType(HorsSurveillance.class)
                .isThrownBy(() -> antimicrobiens().cloreSurveillance(sansSurveillance, versionLue, close));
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
        Page<AntimicrobienVue> page = lecture().lister(locataire, LocalDate.parse("2094-06-30"), new Pagination(1, 2));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.elements()).extracting(AntimicrobienVue::code).containsExactly("AMOX", "MERO");
        AntimicrobienVue amox = page.elements().getFirst();
        assertThat(amox.etat().estSousSurveillance()).isTrue();
        assertThat(amox.version()).isZero();
        assertThat(amox.classeAtc()).isEqualTo("J01CR");
        assertThat(amox.libelles()).containsEntry("en-CA", "Piperacillin-tazobactam");
        assertThat(amox.etat().dddEnVigueur()).containsExactly(
                new DddVue("IV", new BigDecimal("14"), "G", AntimicrobienFabrique.DDD_INITIALE),
                new DddVue("PO", new BigDecimal("2"), "G", AntimicrobienFabrique.DDD_INITIALE));
        assertThat(amox.etat().historiqueDdd()).extracting(DddVue::effetDu).containsExactly(AntimicrobienFabrique.DDD_INITIALE,
                AntimicrobienFabrique.DDD_REVISEE, AntimicrobienFabrique.DDD_INITIALE);
        assertThat(amox.etat().surveillances()).containsExactly(
                new PeriodeSurveillanceVue(AntimicrobienFabrique.SURVEILLANCE_CLOSE_DEBUT,
                        Optional.of(AntimicrobienFabrique.SURVEILLANCE_CLOSE_FIN)),
                new PeriodeSurveillanceVue(AntimicrobienFabrique.SURVEILLANCE_EN_COURS, Optional.empty()));
        assertThat(page.elements().get(1).etat().dddEnVigueur()).isEmpty();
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

    @Test
    default void doitLireUnAntimicrobienEtSaVersionDansSonTenantSeulement() {
        // Arrange
        Antimicrobien lu = enregistre("CEFAZ");
        antimicrobiens().ajouterDdd(lu, reviser(lu), AntimicrobienFabrique.ddd("IV", "3", FUTUR));

        // Act
        Optional<AntimicrobienVue> vue = lecture().lire(lu.locataire(), lu.id(), FUTUR);

        // Assert
        assertThat(vue).get().extracting(AntimicrobienVue::code, AntimicrobienVue::version).containsExactly("CEFAZ", 1L);
        assertThat(vue.orElseThrow().etat().dddEnVigueur()).extracting(DddVue::effetDu).contains(FUTUR);
        assertThat(lecture().lire(new LocataireId(UUID.randomUUID()), lu.id(), FUTUR)).isEmpty();
    }
}
