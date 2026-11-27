package ca.vinaitsolution.vinamedic.pharmacie.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.CreerAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DefinirDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.ModifierAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.PlacerSousSurveillanceCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.RetirerDeLaSurveillanceCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.CreerAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DefinirDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.ModifierAntimicrobienGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.PlacerSousSurveillanceGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.RetirerDeLaSurveillanceGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerAntimicrobiensRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerAntimicrobiensGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobiensMemoire;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Gestionnaires du référentiel des antimicrobiens (VM-01) contre la doublure en mémoire. */
class CommandesPharmacieTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-27");
    private static final Map<String, String> LIBELLES = Map.of("fr-CA", "Méropénem", "en-CA", "Meropenem");
    private static final UUID IDENTIFIANT = UUID.fromString("0f3c2b1a-0000-4000-8000-0000000000a1");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final AntimicrobiensMemoire memoire = new AntimicrobiensMemoire();
    private final CreerAntimicrobienGestionnaire creation = new CreerAntimicrobienGestionnaire(memoire, () -> IDENTIFIANT);
    private final ModifierAntimicrobienGestionnaire modification = new ModifierAntimicrobienGestionnaire(memoire);
    private final DefinirDddGestionnaire ddd = new DefinirDddGestionnaire(memoire);
    private final PlacerSousSurveillanceGestionnaire placement = new PlacerSousSurveillanceGestionnaire(memoire);
    private final RetirerDeLaSurveillanceGestionnaire retrait = new RetirerDeLaSurveillanceGestionnaire(memoire);
    private final ListerAntimicrobiensGestionnaire liste = new ListerAntimicrobiensGestionnaire(memoire, new Horloge() {
        @Override
        public Instant maintenant() {
            return Instant.parse("2026-11-27T12:00:00Z");
        }

        @Override
        public LocalDate aujourdhui() {
            return AUJOURDHUI;
        }
    });

    private AntimicrobienId cree() {
        return creation.traiter(new CreerAntimicrobienCommande(locataire, "MERO", LIBELLES, "MER", "J01DH02"));
    }

    @Test
    void doitCreerUnAntimicrobienSansDddNiSurveillance() {
        // Act
        AntimicrobienId id = cree();

        // Assert
        Antimicrobien cree = memoire.parId(locataire, id).orElseThrow();
        assertThat(id.valeur()).isEqualTo(IDENTIFIANT);
        assertThat(cree.description().codeAtc().classe()).isEqualTo("J01DH");
        assertThat(cree.description().abreviation().valeur()).isEqualTo("MER");
        assertThat(cree.ddd()).isEmpty();
    }

    @Test
    void doitRapporterToutesLesErreursDeSaisieEnUneFois() {
        // Arrange
        CreerAntimicrobienCommande invalide = new CreerAntimicrobienCommande(locataire, "mero", Map.of(), "", "J01");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(invalide))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(ErreurChamp::champ)
                        .containsExactly("code", "libelles", "abreviation", "codeAtc"));
    }

    @Test
    void doitRefuserUnCodeDejaUtilise() {
        // Arrange
        cree();
        CreerAntimicrobienGestionnaire autreCreation = new CreerAntimicrobienGestionnaire(memoire, UUID::randomUUID);
        CreerAntimicrobienCommande doublon = new CreerAntimicrobienCommande(locataire, "MERO", LIBELLES, "M", "J01DH02");

        // Act & Assert
        assertThatExceptionOfType(CodeAntimicrobienDejaUtilise.class).isThrownBy(() -> autreCreation.traiter(doublon));
    }

    @Test
    void doitModifierLaDescription() {
        // Arrange
        AntimicrobienId id = cree();

        // Act
        modification.traiter(new ModifierAntimicrobienCommande(locataire, id, Map.of("fr-CA", "Méropénème"), "MEROP",
                "J01DH02"));

        // Assert
        Antimicrobien modifie = memoire.parId(locataire, id).orElseThrow();
        assertThat(modifie.description().abreviation().valeur()).isEqualTo("MEROP");
        assertThat(modifie.description().libelles().parLangue()).containsOnly(Map.entry("fr-CA", "Méropénème"));
    }

    @Test
    void doitRefuserUneModificationInvalideAvantDeChercherLAntimicrobien() {
        // Arrange
        ModifierAntimicrobienCommande invalide = new ModifierAntimicrobienCommande(locataire,
                new AntimicrobienId(UUID.randomUUID()), LIBELLES, "MER", "ATC");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> modification.traiter(invalide))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("codeAtc",
                        "pharmacie.antimicrobien.atc-invalide")));
    }

    @Test
    void doitTenirPourIntrouvableLAntimicrobienDUnAutreTenant() {
        // Arrange
        AntimicrobienId id = cree();
        ModifierAntimicrobienCommande voisine = new ModifierAntimicrobienCommande(new LocataireId(UUID.randomUUID()), id,
                LIBELLES, "MER", "J01DH02");

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> modification.traiter(voisine));
    }

    @Test
    void doitDefinirUneDddDatee() {
        // Arrange
        AntimicrobienId id = cree();

        // Act
        ddd.traiter(new DefinirDddCommande(locataire, id, "IV", new BigDecimal("3"), "g", AntimicrobienFabrique.REVISION_2019));

        // Assert
        assertThat(memoire.parId(locataire, id).orElseThrow().ddd()).containsExactly(AntimicrobienFabrique.ddd("IV", "3",
                AntimicrobienFabrique.REVISION_2019));
    }

    @Test
    void doitRapporterToutesLesErreursDUneDdd() {
        // Arrange
        DefinirDddCommande invalide = new DefinirDddCommande(locataire, new AntimicrobienId(UUID.randomUUID()), "iv",
                BigDecimal.ZERO, "", null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ddd.traiter(invalide))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("voie", "pharmacie.ddd.voie-invalide"),
                        new ErreurChamp("quantite", "pharmacie.ddd.quantite-invalide"),
                        new ErreurChamp("unite", "pharmacie.ddd.unite-invalide"),
                        new ErreurChamp("effetDu", "commun.validation.requis")));
    }

    @Test
    void doitRefuserUneDddPourUnAntimicrobienInconnu() {
        // Arrange
        DefinirDddCommande inconnue = new DefinirDddCommande(locataire, new AntimicrobienId(UUID.randomUUID()), "IV",
                BigDecimal.ONE, "g", AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> ddd.traiter(inconnue));
    }

    @Test
    void doitPlacerPuisRetirerDeLaSurveillance() {
        // Arrange
        AntimicrobienId id = cree();
        placement.traiter(new PlacerSousSurveillanceCommande(locataire, id, LocalDate.parse("2026-01-01")));

        // Act
        retrait.traiter(new RetirerDeLaSurveillanceCommande(locataire, id, LocalDate.parse("2026-07-01")));

        // Assert
        Antimicrobien retire = memoire.parId(locataire, id).orElseThrow();
        assertThat(retire.estSousSurveillanceLe(LocalDate.parse("2026-06-30"))).isTrue();
        assertThat(retire.estSousSurveillanceLe(LocalDate.parse("2026-07-01"))).isFalse();
    }

    @Test
    void doitRefuserDePlacerSousSurveillanceUnAntimicrobienInconnu() {
        // Arrange
        PlacerSousSurveillanceCommande inconnue = new PlacerSousSurveillanceCommande(locataire,
                new AntimicrobienId(UUID.randomUUID()), AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> placement.traiter(inconnue));
    }

    @Test
    void doitRefuserDeRetirerUnAntimicrobienInconnu() {
        // Arrange
        RetirerDeLaSurveillanceCommande inconnue = new RetirerDeLaSurveillanceCommande(locataire,
                new AntimicrobienId(UUID.randomUUID()), AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> retrait.traiter(inconnue));
    }

    @Test
    void doitListerAvecLEtatDuJourDeLHorloge() {
        // Arrange
        AntimicrobienId id = cree();
        placement.traiter(new PlacerSousSurveillanceCommande(locataire, id, AUJOURDHUI));

        // Act
        Page<AntimicrobienVue> page = liste.traiter(new ListerAntimicrobiensRequete(locataire, new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).singleElement().satisfies(vue -> {
            assertThat(vue.code()).isEqualTo("MERO");
            assertThat(vue.estSousSurveillance()).isTrue();
            assertThat(vue.surveillances()).containsExactly(new PeriodeSurveillanceVue(AUJOURDHUI, Optional.empty()));
            assertThat(vue.libelles()).isEqualTo(LIBELLES);
        });
    }
}
