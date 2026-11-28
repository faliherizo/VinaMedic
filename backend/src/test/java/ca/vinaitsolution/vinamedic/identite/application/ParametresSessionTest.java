package ca.vinaitsolution.vinamedic.identite.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.commande.DefinirParametresSessionCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire.DefinirParametresSessionGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.LireParametresSessionRequete;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.LireParametresSessionGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.vue.ParametresSessionVue;
import ca.vinaitsolution.vinamedic.identite.doublure.ParametresSessionMemoire;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lecture et définition du délai d'inactivité du tenant (ST-25). */
class ParametresSessionTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ParametresSessionMemoire memoire = new ParametresSessionMemoire();
    private final LireParametresSessionGestionnaire lecture = new LireParametresSessionGestionnaire(memoire);
    private final DefinirParametresSessionGestionnaire definition = new DefinirParametresSessionGestionnaire(memoire);

    @Test
    void doitRendreLeDelaiParDefautAvantToutReglage() {
        // Act
        ParametresSessionVue vue = lecture.traiter(new LireParametresSessionRequete(locataire)).orElseThrow();

        // Assert
        assertThat(vue.inactiviteMinutes()).isEqualTo(30);
    }

    @Test
    void doitRendreLeDelaiDefini() {
        // Arrange
        definition.traiter(new DefinirParametresSessionCommande(locataire, 45, null));

        // Act
        ParametresSessionVue vue = lecture.traiter(new LireParametresSessionRequete(locataire)).orElseThrow();

        // Assert
        assertThat(vue.inactiviteMinutes()).isEqualTo(45);
    }

    @Test
    void doitConserverLaDureeAbsolueDuTenantQuandElleNEstPasFournie() {
        // Arrange
        definition.traiter(new DefinirParametresSessionCommande(locataire, 30, 120));

        // Act
        definition.traiter(new DefinirParametresSessionCommande(locataire, 45, null, false));

        // Assert
        assertThat(lecture.traiter(new LireParametresSessionRequete(locataire)).orElseThrow())
                .isEqualTo(new ParametresSessionVue(45, 120));
    }

    @Test
    void doitSEnRemettreALaPlateformeQuandLaDureeAbsolueEstFournieSansValeur() {
        // Arrange
        definition.traiter(new DefinirParametresSessionCommande(locataire, 30, 120));

        // Act
        definition.traiter(new DefinirParametresSessionCommande(locataire, 30, null, true));

        // Assert
        assertThat(lecture.traiter(new LireParametresSessionRequete(locataire)).orElseThrow().dureeAbsolueMinutes()).isNull();
    }

    @Test
    void doitLaisserLaDureeDeLaPlateformeAUnTenantSansReglageQuandElleNEstPasFournie() {
        // Act
        definition.traiter(new DefinirParametresSessionCommande(locataire, 45, null, false));

        // Assert
        assertThat(lecture.traiter(new LireParametresSessionRequete(locataire)).orElseThrow())
                .isEqualTo(new ParametresSessionVue(45, null));
    }

    @Test
    void doitRefuserUnDelaiAbsent() {
        // Arrange
        DefinirParametresSessionCommande commande = new DefinirParametresSessionCommande(locataire, null, null);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definition.traiter(commande));
    }
}
