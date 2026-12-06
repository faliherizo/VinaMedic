package ca.vinaitsolution.vinamedic.pharmacie.application;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.RecevoirAdministrationCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.RecevoirAdministrationGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.TraductionAdministrationGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement.AdministrationEnregistree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AdministrationRefusee;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.ActionAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationsMemoire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HistoriqueIncoherent;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobiensMemoire;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.CataloguesPharmacieFixes;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ParametresPharmacieMemoire;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Réception d'une administration par la pharmacie (VM-04, CA-2, CA-3, CA-4, CA-6, CA-9) : traduction par les correspondances
 * en vigueur, ajout seul, corrections qui clôturent, événement publié.
 */
class RecevoirAdministrationGestionnaireTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-27T13:00:00Z");
    private static final Horloge HORLOGE = new Horloge() {
        @Override
        public Instant maintenant() {
            return MAINTENANT;
        }

        @Override
        public LocalDate aujourdhui() {
            return LocalDate.parse("2026-11-27");
        }
    };
    private static final LocalDateTime MATIN = LocalDateTime.parse("2026-11-27T08:00");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final String patient = UUID.randomUUID().toString();
    private final String sejour = UUID.randomUUID().toString();
    private final AntimicrobiensMemoire antimicrobiens = new AntimicrobiensMemoire();
    private final AdministrationsMemoire administrations = new AdministrationsMemoire(antimicrobiens);
    private final ParametresPharmacieMemoire parametres = new ParametresPharmacieMemoire();
    private final CataloguesPharmacieFixes catalogues = new CataloguesPharmacieFixes()
            .correspondre(CataloguesPharmacieFixes.MEDICAMENTS, "GESPHARX", "GX-PIPTAZ45", "PIP-TAZO")
            .correspondre(CataloguesPharmacieFixes.MEDICAMENTS, "GESPHARX", "GX-ORPHELIN", "AUTRE")
            .correspondre(CataloguesPharmacieFixes.MEDICAMENTS, "GESPHARX", "GX-MALFORME", "pip tazo")
            .correspondre(CataloguesPharmacieFixes.VOIES, "GESPHARX", "IV", "IV")
            .correspondre(CataloguesPharmacieFixes.VOIES, "GESPHARX", "IV-MAL", "iv mal")
            .correspondre(CataloguesPharmacieFixes.UNITES, "GESPHARX", "g", "G")
            .correspondre(CataloguesPharmacieFixes.UNITES, "GESPHARX", "g-mal", "g mal");
    private final List<EvenementDomaine> publies = new ArrayList<>();
    private Optional<CatalogueRef> medicaments = Optional.of(new CatalogueRef(CataloguesPharmacieFixes.MEDICAMENTS));
    private final DesignationsCatalogues designations = (tenant, role) -> TraductionAdministrationGestionnaire.ROLE_MEDICAMENT
            .equals(role) ? medicaments.map(CatalogueRef::valeur) : Optional.empty();
    private final RecevoirAdministrationGestionnaire reception = new RecevoirAdministrationGestionnaire(administrations,
            new TraductionAdministrationGestionnaire(parametres, new TraductionAdministrationGestionnaire.Referentiels(designations,
                    catalogues, antimicrobiens)), new RecevoirAdministrationGestionnaire.Outils(UUID::randomUUID, HORLOGE,
                    publies::add));
    private Antimicrobien antimicrobien;

    @BeforeEach
    void configurer() {
        antimicrobien = AntimicrobienFabrique.antimicrobien(locataire, "PIP-TAZO");
        antimicrobiens.ajouter(antimicrobien);
        designer(Optional.of(new CatalogueRef(CataloguesPharmacieFixes.VOIES)),
                Optional.of(new CatalogueRef(CataloguesPharmacieFixes.UNITES)));
    }

    private void designer(Optional<CatalogueRef> voies, Optional<CatalogueRef> unites) {
        ParametresPharmacie courants = parametres.charger(locataire);
        VersionAgregat lue = courants.revision().version();
        courants.designer(new ParametresPharmacie.Designation(voies, unites), new Modification(lue, new Acteur("admin"), MAINTENANT));
        parametres.enregistrer(courants, lue);
    }

    private AdministrationRecueVue recue(String action, boolean estAdministree, AdministrationRecueVue.Dose dose) {
        return new AdministrationRecueVue(patient, Optional.of(sejour), new AdministrationRecueVue.Source("GESPHARX-HULL",
                "GESPHARX", "EXE-77-1", "MSG-" + action), action, estAdministree, dose, MATIN, Optional.of("Q8H"), Optional.of("ORD-77"), Optional.empty());
    }

    private static AdministrationRecueVue.Dose dose(String medicament, String quantite, String unite, String voie) {
        return new AdministrationRecueVue.Dose(medicament, new BigDecimal(quantite), unite, voie);
    }

    private static AdministrationRecueVue.Dose dose() {
        return dose("GX-PIPTAZ45", "4.5", "g", "IV");
    }

    private boolean recevoir(AdministrationRecueVue administration) {
        return reception.traiter(new RecevoirAdministrationCommande(locataire, administration));
    }

    @Test
    void doitEnregistrerLAdministrationTraduiteAuJourPres() {
        // Act
        boolean enregistree = recevoir(recue("AJOUT", true, dose()));

        // Assert
        assertThat(enregistree).isTrue();
        Administration ligne = administrations.lignes().getFirst();
        assertThat(ligne.action()).isEqualTo(ActionAdministration.AJOUT);
        assertThat(ligne.jour()).isEqualTo(LocalDate.parse("2026-11-27"));
        assertThat(ligne.recueLe()).isEqualTo(MAINTENANT);
        assertThat(ligne.faits().dose().antimicrobien()).isEqualTo(antimicrobien.id());
        assertThat(ligne.faits().dose().quantite()).isEqualTo(new QuantiteAdministree(new BigDecimal("4.5")));
        assertThat(ligne.faits().dose().unite().code()).isEqualTo("G");
        assertThat(ligne.faits().dose().voie().code()).isEqualTo("IV");
        assertThat(ligne.faits().sejour()).get().extracting(ref -> ref.valeur().toString()).isEqualTo(sejour);
        assertThat(ligne.faits().prescription().frequence()).contains("Q8H");
        assertThat(ligne.origine().controle()).isEqualTo("MSG-AJOUT");
        assertThat(publies).containsExactly(ligne.evenement());
    }

    @Test
    void doitEnregistrerSansSejourQuandIlEstInconnu() {
        // Arrange
        AdministrationRecueVue sansSejour = new AdministrationRecueVue(patient, Optional.empty(),
                new AdministrationRecueVue.Source("GESPHARX-HULL", "GESPHARX", "EXE-9", "MSG-9"), "AJOUT", true, dose(), MATIN, Optional.empty(),
                Optional.empty(), Optional.empty());

        // Act
        recevoir(sansSejour);

        // Assert
        assertThat(administrations.lignes().getFirst().faits().sejour()).isEmpty();
    }

    @Test
    void doitIgnorerUnAjoutDejaEnVigueurMemeSousUnAutreMessage() {
        // Arrange
        recevoir(recue("AJOUT", true, dose()));

        // Act
        boolean enregistree = recevoir(recue("AJOUT", true, dose()));

        // Assert
        assertThat(enregistree).isFalse();
        assertThat(administrations.lignes()).hasSize(1);
        assertThat(publies).hasSize(1);
    }

    @Test
    void doitRefuserDeRessusciterUneAdministrationAnnulee() {
        // Arrange
        recevoir(recue("AJOUT", true, dose()));
        recevoir(recue("ANNULATION", true, dose()));
        AdministrationRecueVue reajout = recue("AJOUT", true, dose());

        // Act & Assert
        assertThatThrownBy(() -> recevoir(reajout)).isInstanceOf(AdministrationRefusee.class)
                .hasMessage(AdministrationRefusee.DEJA_ANNULEE);
    }

    @Test
    void doitSignalerUnHistoriqueIncoherentPlutotQuEchouer() {
        // Arrange
        Administration.Faits faits = AdministrationFabrique.faits(new PatientRef(UUID.randomUUID()), antimicrobien, MATIN);
        administrations.forcer(AdministrationFabrique.ajout(faits, locataire, "EXE-77-1"));
        administrations.forcer(AdministrationFabrique.ajout(faits, locataire, "EXE-77-1"));
        AdministrationRecueVue ajout = recue("AJOUT", true, dose());

        // Act & Assert
        assertThatThrownBy(() -> recevoir(ajout)).isInstanceOf(HistoriqueIncoherent.class);
    }

    @Test
    void doitRefuserUneActionInconnue() {
        // Arrange
        AdministrationRecueVue inconnue = recue("SUPPRESSION", true, dose());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> recevoir(inconnue));
    }

    @Test
    void doitNeRienEnregistrerPourUneDoseNonAdministree() {
        // Act
        boolean enregistree = recevoir(recue("AJOUT", false, dose()));

        // Assert
        assertThat(enregistree).isFalse();
        assertThat(administrations.lignes()).isEmpty();
        assertThat(publies).isEmpty();
    }

    @Test
    void doitRemplacerLAdministrationEnVigueurParUneNouvelleLigne() {
        // Arrange
        recevoir(recue("AJOUT", true, dose()));

        // Act
        boolean enregistree = recevoir(recue("REMPLACEMENT", true, dose("GX-PIPTAZ45", "2.25", "g", "IV")));

        // Assert
        assertThat(enregistree).isTrue();
        Administration originale = administrations.lignes().getFirst();
        Administration remplacement = administrations.lignes().getLast();
        assertThat(remplacement.action()).isEqualTo(ActionAdministration.REMPLACEMENT);
        assertThat(remplacement.cloture()).contains(originale.id());
        assertThat(remplacement.faits().dose().quantite().valeur()).isEqualByComparingTo("2.25");
        assertThat(originale.faits().dose().quantite().valeur()).isEqualByComparingTo("4.5");
        assertThat(publies).extracting(evenement -> ((AdministrationEnregistree) evenement).action())
                .containsExactly("AJOUT", "REMPLACEMENT");
    }

    @ParameterizedTest(name = "{0}, administrée : {1} → annulation")
    @CsvSource({"ANNULATION,true", "ANNULATION,false", "REMPLACEMENT,false"})
    void doitAnnulerLAdministrationEnVigueur(String action, boolean estAdministree) {
        // Arrange
        recevoir(recue("AJOUT", true, dose()));

        // Act
        recevoir(recue(action, estAdministree, dose("GX-INCONNU", "1", "x", "y")));

        // Assert
        Administration annulation = administrations.lignes().getLast();
        assertThat(annulation.action()).isEqualTo(ActionAdministration.ANNULATION);
        assertThat(annulation.faits()).isEqualTo(administrations.lignes().getFirst().faits());
        assertThat(administrations.enVigueur(locataire, AdministrationFabrique.cle("EXE-77-1"))).isEmpty();
    }

    @ParameterizedTest(name = "{0} sans administration en vigueur : refusé")
    @CsvSource({"REMPLACEMENT", "ANNULATION"})
    void doitRefuserUneCorrectionSansAdministrationEnVigueur(String action) {
        // Arrange
        AdministrationRecueVue correction = recue(action, true, dose());

        // Act & Assert
        assertThatThrownBy(() -> recevoir(correction)).isInstanceOf(AdministrationRefusee.class)
                .hasMessage(AdministrationRefusee.ORIGINALE);
    }

    @ParameterizedTest(name = "{0} / {1} / {2} : {3}")
    @CsvSource({"GX-INCONNU,g,IV,pharmacie.administration.medicament-sans-correspondance",
            "GX-ORPHELIN,g,IV,pharmacie.administration.antimicrobien-inconnu",
            "GX-MALFORME,g,IV,pharmacie.administration.antimicrobien-inconnu",
            "GX-PIPTAZ45,g,PO,pharmacie.administration.voie-sans-correspondance",
            "GX-PIPTAZ45,g,IV-MAL,pharmacie.administration.voie-sans-correspondance",
            "GX-PIPTAZ45,mg,IV,pharmacie.administration.unite-sans-correspondance",
            "GX-PIPTAZ45,g-mal,IV,pharmacie.administration.unite-sans-correspondance"})
    void doitRefuserUnCodeSansCorrespondanceUtilisable(String medicament, String unite, String voie, String code) {
        // Arrange
        AdministrationRecueVue administration = recue("AJOUT", true, dose(medicament, "4.5", unite, voie));

        // Act & Assert
        assertThatThrownBy(() -> recevoir(administration)).isInstanceOf(AdministrationRefusee.class).hasMessage(code);
    }

    @Test
    void doitRefuserLeMedicamentTantQueLeCatalogueNEstPasDesigne() {
        // Arrange
        medicaments = Optional.empty();
        AdministrationRecueVue administration = recue("AJOUT", true, dose());

        // Act & Assert
        assertThatThrownBy(() -> recevoir(administration)).hasMessage(AdministrationRefusee.MEDICAMENT);
    }

    @Test
    void doitRefuserLaVoieTantQueLeCatalogueNEstPasDesigne() {
        // Arrange
        designer(Optional.empty(), Optional.of(new CatalogueRef(CataloguesPharmacieFixes.UNITES)));
        AdministrationRecueVue administration = recue("AJOUT", true, dose());

        // Act & Assert
        assertThatThrownBy(() -> recevoir(administration)).hasMessage(AdministrationRefusee.VOIE);
    }

    @Test
    void doitRefuserUneQuantiteNulleEnNommantLeChamp() {
        // Arrange
        AdministrationRecueVue administration = recue("AJOUT", true, dose("GX-PIPTAZ45", "0", "g", "IV"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> recevoir(administration))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(QuantiteAdministree.INVALIDE));
    }
}
