package ca.vinaitsolution.vinamedic.pharmacie.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.AnnulerDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.AnnulerRetraitCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.CorrigerDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.AnnulerDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.AnnulerRetraitGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.CorrigerDddGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerReprisesRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerReprisesGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.validator.DoseDesigneeValidator;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.RepriseVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobiensMemoire;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.CataloguesPharmacieFixes;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ParametresPharmacieMemoire;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Gestionnaires de la reprise du référentiel (VM-01-R, ADR 0057) contre les doublures en mémoire : annulation d'une DDD future,
 * correction d'une DDD en vigueur, annulation d'un retrait programmé, journal paginé dont les auteurs sont nommés.
 */
class RepriseGestionnairesTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-12-02");
    private static final LocalDate EN_2090 = LocalDate.parse("2090-06-01");
    private static final Instant MAINTENANT = Instant.parse("2026-12-02T15:00:00Z");
    private static final Acteur PHARMACIENNE = new Acteur("pharmacienne-r");
    private static final String MOTIF = "Saisie erronée signalée par la pharmacienne";

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final AntimicrobiensMemoire memoire = new AntimicrobiensMemoire();
    private final ParametresPharmacieMemoire parametres = new ParametresPharmacieMemoire();
    private final ListerReprisesGestionnaire journal = new ListerReprisesGestionnaire(memoire, (tenant, auteur) ->
            auteur.equals(PHARMACIENNE) ? Optional.of("Pharm. Rose Tremblay") : Optional.empty());

    private static Horloge horloge(LocalDate aujourdhui) {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return MAINTENANT;
            }

            @Override
            public LocalDate aujourdhui() {
                return aujourdhui;
            }
        };
    }

    private AntimicrobienId enregistre(Antimicrobien antimicrobien) {
        memoire.ajouter(antimicrobien);
        return antimicrobien.id();
    }

    private AntimicrobienId historise() {
        return enregistre(AntimicrobienFabrique.historise(locataire, "PIP-TAZO"));
    }

    private AnnulerDddCommande annulation(AntimicrobienId id, String voie, LocalDate effetDu, String motif) {
        return new AnnulerDddCommande(locataire, id, voie, effetDu, motif, VersionAgregat.INITIALE, PHARMACIENNE);
    }

    private CorrigerDddCommande correction(AntimicrobienId id, CorrigerDddCommande.Dose dose) {
        return new CorrigerDddCommande(locataire, id, dose, MOTIF, VersionAgregat.INITIALE, PHARMACIENNE);
    }

    private CorrigerDddGestionnaire correcteur() {
        ParametresPharmacie lus = parametres.charger(locataire);
        lus.designer(new ParametresPharmacie.Designation(Optional.of(new CatalogueRef(CataloguesPharmacieFixes.VOIES)),
                Optional.of(new CatalogueRef(CataloguesPharmacieFixes.UNITES))), new Modification(VersionAgregat.INITIALE,
                PHARMACIENNE, MAINTENANT));
        parametres.enregistrer(lus, VersionAgregat.INITIALE);
        return new CorrigerDddGestionnaire(memoire, new DoseDesigneeValidator(parametres, new CataloguesPharmacieFixes()),
                horloge(EN_2090));
    }

    private Page<RepriseVue> journalDe(AntimicrobienId id) {
        return journal.traiter(new ListerReprisesRequete(locataire, id, new Pagination(1, 20)));
    }

    @Test
    void doitAnnulerUneDddFutureEtRendreLaNouvelleVersion() {
        // Arrange
        AntimicrobienId id = historise();
        AnnulerDddGestionnaire annuleur = new AnnulerDddGestionnaire(memoire, horloge(AUJOURDHUI));

        // Act
        VersionAgregat nouvelle = annuleur.traiter(annulation(id, "IV", AntimicrobienFabrique.DDD_REVISEE, MOTIF));

        // Assert
        assertThat(nouvelle).isEqualTo(new VersionAgregat(1));
        assertThat(memoire.parId(locataire, id).orElseThrow().historique().ddd()).hasSize(2);
    }

    @Test
    void doitNommerLAuteurDeLaRepriseAuJournal() {
        // Arrange
        AntimicrobienId id = historise();
        new AnnulerDddGestionnaire(memoire, horloge(AUJOURDHUI)).traiter(annulation(id, "IV", AntimicrobienFabrique.DDD_REVISEE, MOTIF));

        // Act
        Page<RepriseVue> reprises = journalDe(id);

        // Assert
        assertThat(reprises.elements()).singleElement().satisfies(reprise -> {
            assertThat(reprise.trace().auteur()).contains("Pharm. Rose Tremblay");
            assertThat(reprise.trace().motif()).isEqualTo(MOTIF);
            assertThat(reprise.trace().le()).isEqualTo(MAINTENANT);
        });
    }

    @Test
    void doitTaireLAuteurQueLAnnuaireNeConnaitPas() {
        // Arrange
        AntimicrobienId id = historise();
        new AnnulerDddGestionnaire(memoire, horloge(AUJOURDHUI)).traiter(new AnnulerDddCommande(locataire, id, "IV",
                AntimicrobienFabrique.DDD_REVISEE, MOTIF, VersionAgregat.INITIALE, new Acteur("inconnu")));

        // Act
        Page<RepriseVue> reprises = journalDe(id);

        // Assert
        assertThat(reprises.elements()).singleElement().satisfies(reprise -> assertThat(reprise.trace().auteur()).isEmpty());
    }

    @Test
    void doitRapporterToutesLesErreursDUneAnnulationEnUneFois() {
        // Arrange
        AntimicrobienId id = historise();
        AnnulerDddGestionnaire annuleur = new AnnulerDddGestionnaire(memoire, horloge(AUJOURDHUI));
        AnnulerDddCommande invalide = annulation(id, "iv", null, "court");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> annuleur.traiter(invalide))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(ErreurChamp::champ)
                        .containsExactly("voie", "effetDu", "motif"));
    }

    @Test
    void doitTenirPourIntrouvableLAnnulationDUnAntimicrobienAbsent() {
        // Arrange
        AnnulerDddGestionnaire annuleur = new AnnulerDddGestionnaire(memoire, horloge(AUJOURDHUI));
        AnnulerDddCommande absente = annulation(new AntimicrobienId(UUID.randomUUID()), "IV", AntimicrobienFabrique.DDD_REVISEE,
                MOTIF);

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> annuleur.traiter(absente));
    }

    @Test
    void doitCorrigerUneDddEnVigueur() {
        // Arrange
        AntimicrobienId id = historise();
        CorrigerDddGestionnaire correcteur = correcteur();

        // Act
        VersionAgregat nouvelle = correcteur.traiter(correction(id, new CorrigerDddCommande.Dose("IV", AntimicrobienFabrique.DDD_INITIALE,
                new BigDecimal("1.4"), "G")));

        // Assert
        assertThat(nouvelle).isEqualTo(new VersionAgregat(1));
        assertThat(memoire.parId(locataire, id).orElseThrow().dddEnVigueurLe(new VoieAdministration("IV"), EN_2090))
                .map(ddd -> ddd.quantite().valeur()).contains(new BigDecimal("1.4"));
        assertThat(journalDe(id).elements()).singleElement().extracting(RepriseVue::nature).isEqualTo("CORRECTION_DDD");
    }

    @Test
    void doitRefuserUneUniteHorsDuCatalogueDesigne() {
        // Arrange
        AntimicrobienId id = historise();
        CorrigerDddGestionnaire correcteur = correcteur();
        CorrigerDddCommande inconnue = correction(id, new CorrigerDddCommande.Dose("IV", AntimicrobienFabrique.DDD_INITIALE,
                new BigDecimal("1.4"), "UI"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> correcteur.traiter(inconnue))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("unite",
                        "pharmacie.ddd.unite-inconnue")));
    }

    @Test
    void doitRapporterToutesLesErreursDUneCorrectionEnUneFois() {
        // Arrange
        AntimicrobienId id = historise();
        CorrigerDddGestionnaire correcteur = correcteur();
        CorrigerDddCommande invalide = new CorrigerDddCommande(locataire, id, new CorrigerDddCommande.Dose("", null, BigDecimal.ZERO,
                ""), null, VersionAgregat.INITIALE, PHARMACIENNE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> correcteur.traiter(invalide))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(ErreurChamp::champ)
                        .containsExactly("voie", "quantite", "unite", "effetDu", "motif"));
    }

    @Test
    void doitTenirPourIntrouvableLaCorrectionDUnAntimicrobienAbsent() {
        // Arrange
        CorrigerDddGestionnaire correcteur = correcteur();
        CorrigerDddCommande absente = correction(new AntimicrobienId(UUID.randomUUID()), new CorrigerDddCommande.Dose("IV",
                AntimicrobienFabrique.DDD_INITIALE, BigDecimal.ONE, "G"));

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> correcteur.traiter(absente));
    }

    @Test
    void doitAnnulerLeRetraitProgramme() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(locataire, "PIP-TAZO");
        antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2097-01-01"), AUJOURDHUI,
                AntimicrobienFabrique.modification(antimicrobien));
        AntimicrobienId id = enregistre(antimicrobien);
        AnnulerRetraitGestionnaire annuleur = new AnnulerRetraitGestionnaire(memoire, horloge(AUJOURDHUI));

        // Act
        VersionAgregat nouvelle = annuleur.traiter(new AnnulerRetraitCommande(locataire, id, MOTIF, new VersionAgregat(1),
                PHARMACIENNE));

        // Assert
        assertThat(nouvelle).isEqualTo(new VersionAgregat(2));
        assertThat(memoire.parId(locataire, id).orElseThrow().historique().surveillances()).last()
                .isEqualTo(PeriodeSurveillance.ouverteLe(AntimicrobienFabrique.SURVEILLANCE_EN_COURS));
    }

    @Test
    void doitExigerLeMotifDeLAnnulationDuRetrait() {
        // Arrange
        AntimicrobienId id = historise();
        AnnulerRetraitGestionnaire annuleur = new AnnulerRetraitGestionnaire(memoire, horloge(AUJOURDHUI));
        AnnulerRetraitCommande sansMotif = new AnnulerRetraitCommande(locataire, id, " ", VersionAgregat.INITIALE, PHARMACIENNE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> annuleur.traiter(sansMotif))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting(ErreurChamp::champ).containsExactly("motif"));
    }

    @Test
    void doitTenirPourIntrouvableLAnnulationDuRetraitDUnAntimicrobienAbsent() {
        // Arrange
        AnnulerRetraitGestionnaire annuleur = new AnnulerRetraitGestionnaire(memoire, horloge(AUJOURDHUI));
        AnnulerRetraitCommande absente = new AnnulerRetraitCommande(locataire, new AntimicrobienId(UUID.randomUUID()), MOTIF,
                VersionAgregat.INITIALE, PHARMACIENNE);

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> annuleur.traiter(absente));
    }

    @Test
    void doitTenirPourIntrouvableLeJournalDUnAntimicrobienAbsent() {
        // Arrange
        ListerReprisesRequete absent = new ListerReprisesRequete(locataire, new AntimicrobienId(UUID.randomUUID()),
                new Pagination(1, 20));

        // Act & Assert
        assertThatExceptionOfType(AntimicrobienIntrouvable.class).isThrownBy(() -> journal.traiter(absent));
    }
}
