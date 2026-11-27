package ca.vinaitsolution.vinamedic.pharmacie.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DesignerParametresPharmacieCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.DesignerParametresPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.LireParametresPharmacieRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.LireParametresPharmacieGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ParametresPharmacieVue;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.CataloguesPharmacieFixes;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ParametresPharmacieMemoire;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Paramètres de la pharmacie (VM-01, ADR 0041) : désignation des catalogues de voies et d'unités, choix proposés. */
class ParametresPharmacieGestionnairesTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ParametresPharmacieMemoire parametres = new ParametresPharmacieMemoire();
    private final CataloguesPharmacieFixes catalogues = new CataloguesPharmacieFixes();
    private final DesignerParametresPharmacieGestionnaire designation = new DesignerParametresPharmacieGestionnaire(parametres,
            catalogues);
    private final LireParametresPharmacieGestionnaire lecture = new LireParametresPharmacieGestionnaire(parametres, catalogues);

    @Test
    void doitProposerLesCataloguesSansChoixTantQueRienNEstDesigne() {
        // Act
        ParametresPharmacieVue vue = lecture.traiter(new LireParametresPharmacieRequete(locataire));

        // Assert
        assertThat(vue.catalogueVoiesId()).isEmpty();
        assertThat(vue.catalogues()).hasSize(2);
        assertThat(vue.choix().voies()).isEmpty();
        assertThat(vue.choix().unites()).isEmpty();
    }

    @Test
    void doitProposerLesValeursEnVigueurDesCataloguesDesignes() {
        // Arrange
        designation.traiter(new DesignerParametresPharmacieCommande(locataire, Optional.of(CataloguesPharmacieFixes.VOIES),
                Optional.of(CataloguesPharmacieFixes.UNITES)));

        // Act
        ParametresPharmacieVue vue = lecture.traiter(new LireParametresPharmacieRequete(locataire));

        // Assert
        assertThat(vue.catalogueVoiesId()).contains(CataloguesPharmacieFixes.VOIES);
        assertThat(vue.catalogueUnitesId()).contains(CataloguesPharmacieFixes.UNITES);
        assertThat(vue.choix().voies()).extracting(ValeurCatalogueVue::code).containsExactly("IV", "PO");
        assertThat(vue.choix().unites()).extracting(ValeurCatalogueVue::code).containsExactly("G", "MG");
    }

    @Test
    void doitRefuserUnCatalogueInconnuEnNommantChaqueChamp() {
        // Arrange
        DesignerParametresPharmacieCommande inconnue = new DesignerParametresPharmacieCommande(locataire,
                Optional.of(UUID.randomUUID()), Optional.of(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> designation.traiter(inconnue))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("catalogueVoiesId", "pharmacie.parametres.catalogue-inconnu"),
                        new ErreurChamp("catalogueUnitesId", "pharmacie.parametres.catalogue-inconnu")));
    }

    @Test
    void doitRetirerUneDesignation() {
        // Arrange
        designation.traiter(new DesignerParametresPharmacieCommande(locataire, Optional.of(CataloguesPharmacieFixes.VOIES),
                Optional.of(CataloguesPharmacieFixes.UNITES)));

        // Act
        designation.traiter(new DesignerParametresPharmacieCommande(locataire, Optional.of(CataloguesPharmacieFixes.VOIES),
                Optional.empty()));

        // Assert
        assertThat(lecture.traiter(new LireParametresPharmacieRequete(locataire)).catalogueUnitesId()).isEmpty();
    }
}
