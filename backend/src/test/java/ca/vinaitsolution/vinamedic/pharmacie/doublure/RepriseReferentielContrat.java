package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.RepriseLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.RepriseVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CirconstancesReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.MotifReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Contrat de la reprise du référentiel (VM-01-R, ADR 0057), exécuté contre la doublure et contre l'adaptateur sur PostgreSQL réel
 * (dont le déclencheur de l'historique) : la reprise répare l'historique, s'inscrit au journal (le plus récent d'abord), avance la
 * version, et se refuse sur une version dépassée.
 */
public interface RepriseReferentielContrat {

    /** Jour civil de la base et de la plateforme : une DDD datée de ce jour est en vigueur et s'enregistre encore (ADR 0041). */
    LocalDate AUJOURDHUI = LocalDate.now(ZoneId.of("America/Toronto"));
    LocalDate FUTUR = LocalDate.parse("2099-01-01");
    MotifReprise MOTIF = new MotifReprise("Saisie erronée signalée par la pharmacienne");

    AntimicrobienRepository antimicrobiens();

    RepriseLecture reprises();

    private Antimicrobien enregistre() {
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "PIP-TAZO");
        antimicrobiens().ajouter(antimicrobien);
        return relu(antimicrobien);
    }

    private Antimicrobien relu(Antimicrobien antimicrobien) {
        return antimicrobiens().parId(antimicrobien.locataire(), antimicrobien.id()).orElseThrow();
    }

    private static CirconstancesReprise circonstances(Antimicrobien lu) {
        return new CirconstancesReprise(MOTIF, AUJOURDHUI, AntimicrobienFabrique.modification(lu));
    }

    private Page<RepriseVue> journal(Antimicrobien antimicrobien) {
        return reprises().lister(antimicrobien.locataire(), antimicrobien.id(), new Pagination(1, 20)).orElseThrow();
    }

    @Test
    default void doitRetirerLaDddAnnuleeEtInscrireLaRepriseAuJournal() {
        // Arrange
        Antimicrobien lu = enregistre();
        VersionAgregat versionLue = lu.revision().version();
        Reprise reprise = lu.annulerDdd(new Reprise.Echeance(Optional.of(new VoieAdministration("IV")),
                AntimicrobienFabrique.DDD_REVISEE), circonstances(lu));

        // Act
        antimicrobiens().reprendre(lu, versionLue, reprise);

        // Assert
        Antimicrobien apres = relu(lu);
        assertThat(apres.historique().ddd()).extracting(DddReference::effetDu).doesNotContain(AntimicrobienFabrique.DDD_REVISEE);
        assertThat(apres.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(journal(lu).elements()).singleElement().satisfies(entree -> {
            assertThat(entree.nature()).isEqualTo("ANNULATION_DDD");
            assertThat(entree.voie()).contains("IV");
            assertThat(entree.changement().avant()).map(DddVue::quantite).contains(new BigDecimal("12.5"));
            assertThat(entree.changement().apres()).isEmpty();
            assertThat(entree.trace().motif()).isEqualTo(MOTIF.valeur());
            assertThat(entree.trace().auteur()).contains(AntimicrobienFabrique.AUTRE_AUTEUR.sujet());
        });
    }

    @Test
    default void doitCorrigerUneDddEnVigueurEnGardantLAvantAuJournal() {
        // Arrange
        Antimicrobien enregistre = enregistre();
        antimicrobiens().ajouterDdd(enregistre, reviser(enregistre), AntimicrobienFabrique.ddd("IM", "14", AUJOURDHUI));
        Antimicrobien lu = relu(enregistre);
        VersionAgregat versionLue = lu.revision().version();
        Reprise reprise = lu.corrigerDdd(AntimicrobienFabrique.ddd("IM", "1.4", AUJOURDHUI), circonstances(lu));

        // Act
        antimicrobiens().reprendre(lu, versionLue, reprise);

        // Assert
        assertThat(relu(lu).dddEnVigueurLe(new VoieAdministration("IM"), AUJOURDHUI)).map(ddd -> ddd.quantite().valeur())
                .contains(new BigDecimal("1.4"));
        assertThat(journal(lu).elements()).singleElement().satisfies(entree -> {
            assertThat(entree.nature()).isEqualTo("CORRECTION_DDD");
            assertThat(entree.changement().avant()).map(DddVue::quantite).contains(new BigDecimal("14"));
            assertThat(entree.changement().apres()).map(DddVue::quantite).contains(new BigDecimal("1.4"));
        });
    }

    @Test
    default void doitRouvrirLaPeriodeDontLeRetraitProgrammeEstAnnule() {
        // Arrange
        Antimicrobien enregistre = enregistre();
        antimicrobiens().cloreSurveillance(enregistre, reviser(enregistre),
                PeriodeSurveillance.ouverteLe(AntimicrobienFabrique.SURVEILLANCE_EN_COURS).closeLe(FUTUR));
        Antimicrobien lu = relu(enregistre);
        VersionAgregat versionLue = lu.revision().version();
        Reprise reprise = lu.annulerRetrait(circonstances(lu));

        // Act
        antimicrobiens().reprendre(lu, versionLue, reprise);

        // Assert
        assertThat(relu(lu).historique().surveillances()).last().isEqualTo(
                PeriodeSurveillance.ouverteLe(AntimicrobienFabrique.SURVEILLANCE_EN_COURS));
        assertThat(journal(lu).elements()).singleElement().satisfies(entree -> {
            assertThat(entree.nature()).isEqualTo("ANNULATION_RETRAIT");
            assertThat(entree.voie()).isEmpty();
            assertThat(entree.date()).isEqualTo(AntimicrobienFabrique.SURVEILLANCE_EN_COURS);
            assertThat(entree.changement().finAvant()).contains(FUTUR);
        });
    }

    @Test
    default void doitListerLeJournalDuPlusRecentAuPlusAncien() {
        // Arrange
        Antimicrobien premier = enregistre();
        antimicrobiens().reprendre(premier, premier.revision().version(), premier.annulerDdd(new Reprise.Echeance(
                Optional.of(new VoieAdministration("IV")), AntimicrobienFabrique.DDD_REVISEE), circonstances(premier)));
        Antimicrobien second = relu(premier);
        VersionAgregat versionLue = second.revision().version();
        Reprise derniere = second.annulerDdd(new Reprise.Echeance(Optional.of(new VoieAdministration("PO")),
                AntimicrobienFabrique.DDD_INITIALE), new CirconstancesReprise(MOTIF, AUJOURDHUI, new Modification(
                second.revision().version(), AntimicrobienFabrique.AUTEUR, AntimicrobienFabrique.MODIFIE_LE.plusSeconds(60))));

        // Act
        antimicrobiens().reprendre(second, versionLue, derniere);

        // Assert
        assertThat(journal(premier).elements()).extracting(RepriseVue::voie)
                .containsExactly(Optional.of("PO"), Optional.of("IV"));
        assertThat(journal(premier).total()).isEqualTo(2);
    }

    @Test
    default void doitRefuserUneRepriseFondeeSurUneVersionDepassee() {
        // Arrange
        Antimicrobien premier = enregistre();
        Antimicrobien second = relu(premier);
        antimicrobiens().reprendre(premier, premier.revision().version(), premier.annulerDdd(new Reprise.Echeance(
                Optional.of(new VoieAdministration("IV")), AntimicrobienFabrique.DDD_REVISEE), circonstances(premier)));
        VersionAgregat depassee = second.revision().version();
        Reprise tardive = second.annulerDdd(new Reprise.Echeance(Optional.of(new VoieAdministration("PO")),
                AntimicrobienFabrique.DDD_INITIALE), circonstances(second));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> antimicrobiens().reprendre(second, depassee, tardive));
    }

    @Test
    default void doitTaireLeJournalDUnAntimicrobienDUnAutreTenant() {
        // Arrange
        Antimicrobien antimicrobien = enregistre();

        // Act
        Optional<Page<RepriseVue>> ailleurs = reprises().lister(new LocataireId(UUID.randomUUID()), antimicrobien.id(),
                new Pagination(1, 20));

        // Assert
        assertThat(ailleurs).isEmpty();
    }

    /** Fait succéder la révision de l'antimicrobien lu (même description) et rend la version lue, comme un gestionnaire. */
    private static VersionAgregat reviser(Antimicrobien lu) {
        VersionAgregat versionLue = lu.revision().version();
        lu.decrire(lu.description(), AntimicrobienFabrique.modification(lu));
        return versionLue;
    }
}
