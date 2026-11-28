package ca.vinaitsolution.vinamedic.pharmacie.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DesignerParametresPharmacieCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DesignerParametresPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.LireParametresPharmacieRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.LireParametresPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ParametresPharmacieVue;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.CataloguesPharmacieFixes;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ParametresPharmacieMemoire;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Paramètres de la pharmacie (VM-01, ADR 0041) : désignation des catalogues de voies et d'unités, choix proposés. */
class ParametresPharmacieGestionnairesTest {

    private static final Acteur ADMINISTRATRICE = new Acteur("administratrice-a");
    private static final Acteur ADMINISTRATEUR = new Acteur("administrateur-b");
    private static final Horloge HORLOGE = new Horloge() {
        @Override
        public Instant maintenant() {
            return Instant.parse("2026-11-27T12:00:00Z");
        }

        @Override
        public LocalDate aujourdhui() {
            return LocalDate.parse("2026-11-27");
        }
    };

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ParametresPharmacieMemoire parametres = new ParametresPharmacieMemoire();
    private final CataloguesPharmacieFixes catalogues = new CataloguesPharmacieFixes();
    private final DesignerParametresPharmacieGestionnaire designation = new DesignerParametresPharmacieGestionnaire(parametres,
            catalogues, HORLOGE);
    private final LireParametresPharmacieGestionnaire lecture = new LireParametresPharmacieGestionnaire(parametres, catalogues,
            (tenant, role) -> "pharmacie.medicament".equals(role) ? Optional.of(CataloguesPharmacieFixes.MEDICAMENTS) : Optional.empty());

    @Test
    void doitProposerLesCataloguesSansChoixTantQueRienNEstDesigne() {
        // Act
        ParametresPharmacieVue vue = lecture.traiter(new LireParametresPharmacieRequete(locataire));

        // Assert
        assertThat(vue.catalogueVoiesId()).isEmpty();
        assertThat(vue.catalogueMedicamentsId()).contains(CataloguesPharmacieFixes.MEDICAMENTS);
        assertThat(vue.catalogues()).hasSize(2);
        assertThat(vue.choix().voies()).isEmpty();
        assertThat(vue.choix().unites()).isEmpty();
        assertThat(vue.version()).isZero();
    }

    @Test
    void doitProposerLesValeursEnVigueurDesCataloguesDesignes() {
        // Arrange
        designation.traiter(new DesignerParametresPharmacieCommande(locataire, Optional.of(CataloguesPharmacieFixes.VOIES),
                Optional.of(CataloguesPharmacieFixes.UNITES), VersionAgregat.INITIALE, ADMINISTRATRICE));

        // Act
        ParametresPharmacieVue vue = lecture.traiter(new LireParametresPharmacieRequete(locataire));

        // Assert
        assertThat(vue.catalogueVoiesId()).contains(CataloguesPharmacieFixes.VOIES);
        assertThat(vue.catalogueUnitesId()).contains(CataloguesPharmacieFixes.UNITES);
        assertThat(vue.choix().voies()).extracting(ValeurCatalogueVue::code).containsExactly("IV", "PO");
        assertThat(vue.choix().unites()).extracting(ValeurCatalogueVue::code).containsExactly("G", "MG");
        assertThat(vue.version()).isEqualTo(1);
    }

    @Test
    void doitRefuserUnCatalogueInconnuEnNommantChaqueChamp() {
        // Arrange
        DesignerParametresPharmacieCommande inconnue = new DesignerParametresPharmacieCommande(locataire,
                Optional.of(UUID.randomUUID()), Optional.of(UUID.randomUUID()), VersionAgregat.INITIALE, ADMINISTRATRICE);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> designation.traiter(inconnue))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("catalogueVoiesId", "pharmacie.parametres.catalogue-inconnu"),
                        new ErreurChamp("catalogueUnitesId", "pharmacie.parametres.catalogue-inconnu")));
    }

    @Test
    void doitRetirerUneDesignationEtRendreLaNouvelleVersion() {
        // Arrange
        VersionAgregat premiere = designation.traiter(new DesignerParametresPharmacieCommande(locataire,
                Optional.of(CataloguesPharmacieFixes.VOIES), Optional.of(CataloguesPharmacieFixes.UNITES), VersionAgregat.INITIALE,
                ADMINISTRATRICE));

        // Act
        VersionAgregat seconde = designation.traiter(new DesignerParametresPharmacieCommande(locataire,
                Optional.of(CataloguesPharmacieFixes.VOIES), Optional.empty(), premiere, ADMINISTRATEUR));

        // Assert
        assertThat(seconde).isEqualTo(new VersionAgregat(2));
        assertThat(lecture.traiter(new LireParametresPharmacieRequete(locataire)).catalogueUnitesId()).isEmpty();
    }

    @Test
    void doitRefuserUneDesignationSurUneVersionDepasseeEnNommantLAuteurCourant() {
        // Arrange
        designation.traiter(new DesignerParametresPharmacieCommande(locataire, Optional.of(CataloguesPharmacieFixes.VOIES),
                Optional.empty(), VersionAgregat.INITIALE, ADMINISTRATEUR));
        DesignerParametresPharmacieCommande depassee = new DesignerParametresPharmacieCommande(locataire, Optional.empty(),
                Optional.empty(), VersionAgregat.INITIALE, ADMINISTRATRICE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> designation.traiter(depassee))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains(ADMINISTRATEUR.sujet()));
    }
}
