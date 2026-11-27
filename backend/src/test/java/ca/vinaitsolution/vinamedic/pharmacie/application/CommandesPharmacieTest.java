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
import ca.vinaitsolution.vinamedic.pharmacie.application.validator.DoseDesigneeValidator;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobiensMemoire;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.CataloguesPharmacieFixes;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ParametresPharmacieMemoire;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Gestionnaires du référentiel des antimicrobiens (VM-01) contre les doublures en mémoire. */
class CommandesPharmacieTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-27");
    private static final Map<String, String> LIBELLES = Map.of("fr-CA", "Méropénem", "en-CA", "Meropenem");
    private static final UUID IDENTIFIANT = UUID.fromString("0f3c2b1a-0000-4000-8000-0000000000a1");
    private static final Horloge HORLOGE = new Horloge() {
        @Override
        public Instant maintenant() {
            return Instant.parse("2026-11-27T12:00:00Z");
        }

        @Override
        public LocalDate aujourdhui() {
            return AUJOURDHUI;
        }
    };

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final AntimicrobiensMemoire memoire = new AntimicrobiensMemoire();
    private final ParametresPharmacieMemoire parametres = new ParametresPharmacieMemoire();
    private final CreerAntimicrobienGestionnaire creation = new CreerAntimicrobienGestionnaire(memoire, () -> IDENTIFIANT);
    private final ModifierAntimicrobienGestionnaire modification = new ModifierAntimicrobienGestionnaire(memoire);
    private final DefinirDddGestionnaire ddd = new DefinirDddGestionnaire(memoire,
            new DoseDesigneeValidator(parametres, new CataloguesPharmacieFixes()), HORLOGE);
    private final PlacerSousSurveillanceGestionnaire placement = new PlacerSousSurveillanceGestionnaire(memoire, HORLOGE);
    private final RetirerDeLaSurveillanceGestionnaire retrait = new RetirerDeLaSurveillanceGestionnaire(memoire, HORLOGE);
    private final ListerAntimicrobiensGestionnaire liste = new ListerAntimicrobiensGestionnaire(memoire, HORLOGE);

    private AntimicrobienId cree() {
        return creation.traiter(new CreerAntimicrobienCommande(locataire, "MERO", LIBELLES, "MER", "J01DH02"));
    }

    private AntimicrobienId creeAvecCataloguesDesignes() {
        parametres.enregistrer(new ParametresPharmacie(locataire, new ParametresPharmacie.Designation(
                Optional.of(new CatalogueRef(CataloguesPharmacieFixes.VOIES)), Optional.of(new CatalogueRef(CataloguesPharmacieFixes.UNITES)))));
        return cree();
    }

    private static DefinirDddCommande dose(LocataireId locataire, AntimicrobienId id, String voie, String unite) {
        return new DefinirDddCommande(locataire, id, voie, new BigDecimal("3"), unite, AUJOURDHUI);
    }

    @Test
    void doitCreerUnAntimicrobienSansHistorique() {
        // Act
        AntimicrobienId id = cree();

        // Assert
        Antimicrobien cree = memoire.parId(locataire, id).orElseThrow();
        assertThat(id.valeur()).isEqualTo(IDENTIFIANT);
        assertThat(cree.description().codeAtc().classe()).isEqualTo("J01DH");
        assertThat(cree.historique()).isEqualTo(Antimicrobien.Historique.VIDE);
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
        modification.traiter(new ModifierAntimicrobienCommande(locataire, id, Map.of("fr-CA", "Méropénème"), "MEROP", "J01DH02"));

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
    void doitDefinirUneDddDateeDontLaVoieEtLUniteSontDesignees() {
        // Arrange
        AntimicrobienId id = creeAvecCataloguesDesignes();

        // Act
        ddd.traiter(dose(locataire, id, "IV", "G"));

        // Assert
        assertThat(memoire.parId(locataire, id).orElseThrow().historique().ddd())
                .containsExactly(AntimicrobienFabrique.ddd("IV", "3", AUJOURDHUI));
    }

    @Test
    void doitNommerLaRegleDesParametresIncompletsSurLaVoieEtLUnite() {
        // Arrange
        DefinirDddCommande sansCatalogue = dose(locataire, cree(), "IV", "G");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ddd.traiter(sansCatalogue))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("voie", "pharmacie.parametres.incomplets"),
                        new ErreurChamp("unite", "pharmacie.parametres.incomplets")));
    }

    @ParameterizedTest(name = "voie {0}, unité {1} → {2} sur {3}")
    @CsvSource({"SC,G,voie,pharmacie.ddd.voie-inconnue", "XX,G,voie,pharmacie.ddd.voie-inconnue",
            "IV,MU,unite,pharmacie.ddd.unite-inconnue"})
    void doitRefuserUneVoieOuUneUniteHorsDuCatalogueDesigne(String voie, String unite, String champ, String code) {
        // Arrange
        DefinirDddCommande horsCatalogue = dose(locataire, creeAvecCataloguesDesignes(), voie, unite);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ddd.traiter(horsCatalogue))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp(champ, code)));
    }

    @Test
    void doitRapporterToutesLesErreursDUneDdd() {
        // Arrange
        DefinirDddCommande invalide = new DefinirDddCommande(locataire, new AntimicrobienId(UUID.randomUUID()), "iv",
                BigDecimal.ZERO, "", AUJOURDHUI.minusDays(1));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ddd.traiter(invalide))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("voie", "pharmacie.ddd.voie-invalide"),
                        new ErreurChamp("quantite", "pharmacie.ddd.quantite-invalide"),
                        new ErreurChamp("unite", "pharmacie.ddd.unite-invalide"),
                        new ErreurChamp("effetDu", "pharmacie.date-effet.passee")));
    }

    @Test
    void doitRefuserUneDddPourUnAntimicrobienInconnu() {
        // Arrange
        creeAvecCataloguesDesignes();
        DefinirDddCommande inconnue = dose(locataire, new AntimicrobienId(UUID.randomUUID()), "IV", "G");

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> ddd.traiter(inconnue));
    }

    @Test
    void doitPlacerPuisRetirerDeLaSurveillance() {
        // Arrange
        AntimicrobienId id = cree();
        placement.traiter(new PlacerSousSurveillanceCommande(locataire, id, AUJOURDHUI));

        // Act
        retrait.traiter(new RetirerDeLaSurveillanceCommande(locataire, id, AUJOURDHUI.plusDays(30)));

        // Assert
        Antimicrobien retire = memoire.parId(locataire, id).orElseThrow();
        assertThat(retire.estSousSurveillanceLe(AUJOURDHUI.plusDays(29))).isTrue();
        assertThat(retire.estSousSurveillanceLe(AUJOURDHUI.plusDays(30))).isFalse();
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
            assertThat(vue.estSousSurveillance()).isTrue();
            assertThat(vue.surveillances()).containsExactly(new PeriodeSurveillanceVue(AUJOURDHUI, Optional.empty()));
        });
    }
}
