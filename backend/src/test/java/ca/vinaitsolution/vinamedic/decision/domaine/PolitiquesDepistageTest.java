package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueDureeDepassee;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Registre des stratégies livrées et validation des paramètres d'une version, chaque erreur nommant son paramètre (EF-23). */
class PolitiquesDepistageTest {

    private final PolitiquesDepistage livrees = PolitiquesDepistage.livrees();

    @Test
    void doitLivrerUneStrategieParTypeDeCritereDansLOrdreDuType() {
        // Act
        List<TypeCritere> types = livrees.toutes().stream().map(PolitiqueDepistage::type).toList();

        // Assert
        assertThat(types).containsExactly(TypeCritere.values());
    }

    @Test
    void doitRefuserDEnregistrerDeuxFoisLaMemeStrategie() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PolitiquesDepistage(List.of(new PolitiqueDureeDepassee(),
                new PolitiqueDureeDepassee())));
    }

    @Test
    void doitRefuserUneStrategieNonEnregistreeSurLeChampStrategie() {
        // Arrange
        PolitiquesDepistage partiel = new PolitiquesDepistage(List.of(new PolitiqueDureeDepassee()));

        // Act & Assert
        assertThatThrownBy(() -> partiel.politique(TypeCritere.PASSAGE_IV_PO)).isInstanceOfSatisfying(ValidationEchouee.class,
                erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("strategie",
                        PolitiquesDepistage.STRATEGIE_NON_LIVREE)));
    }

    @Test
    void doitDeclarerLaCibleCommuneAvantLesParametresPropres() {
        // Act
        List<String> noms = livrees.parametres(TypeCritere.DUREE_DEPASSEE).stream().map(DefinitionParametre::nom).toList();

        // Assert
        assertThat(noms).containsExactly("molecules", "classesAtc", "dureeMaxJours");
    }

    @Test
    void doitNommerChaqueParametreInconnuAbsentOuHorsBornes() {
        // Arrange
        Parametres parametres = new Parametres(Map.of("seuil", "3", "zeta", "1", "molecules", "MERO;VANCO"));

        // Act & Assert
        assertThatThrownBy(() -> livrees.valider(TypeCritere.DUREE_DEPASSEE, parametres))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs()).containsExactly(
                        new ErreurChamp("parametres.seuil", Parametres.NOM_INVALIDE),
                        new ErreurChamp("parametres.zeta", Parametres.NOM_INVALIDE),
                        new ErreurChamp("parametres.molecules", DefinitionParametre.FORMAT_INVALIDE),
                        new ErreurChamp("parametres.dureeMaxJours", DefinitionParametre.OBLIGATOIRE)));
    }

    @Test
    void doitVerifierLaCoherenceDesParametresUneFoisChacunValide() {
        // Act & Assert
        assertThatThrownBy(() -> livrees.valider(TypeCritere.PRESCRIPTION_HORS_PARAMETRES, new Parametres(Map.of("unite", "G"))))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .extracting(ErreurChamp::champ).containsExactly("parametres.doseMax"));
    }

    @Test
    void doitAdmettreDesParametresValides() {
        // Arrange
        Parametres parametres = new Parametres(Map.of("dureeMaxJours", "7", "classesAtc", "J01DH, J01XA"));

        // Act
        livrees.valider(TypeCritere.DUREE_DEPASSEE, parametres);

        // Assert
        assertThat(Arrays.stream(TypeCritere.values()).map(type -> livrees.politique(type).type()))
                .containsExactly(TypeCritere.values());
    }
}
