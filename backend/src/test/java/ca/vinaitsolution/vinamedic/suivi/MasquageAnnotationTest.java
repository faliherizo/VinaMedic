package ca.vinaitsolution.vinamedic.suivi;

import ca.vinaitsolution.vinamedic.decision.application.vue.ResumeAlertesVue;
import ca.vinaitsolution.vinamedic.suivi.api.dto.EntreeListeReponse;
import ca.vinaitsolution.vinamedic.suivi.api.dto.InscriptionUsagerListeDemande;
import ca.vinaitsolution.vinamedic.suivi.api.dto.ModificationUsagerListeDemande;
import ca.vinaitsolution.vinamedic.suivi.api.dto.UsagerListeReponse;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.EntreeListeJpa;
import ca.vinaitsolution.vinamedic.suivi.infrastructure.persistance.jpa.ListeTravailJpa;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Normes §3.4 : l'annotation d'un usager (renseignement clinique possible) n'apparaît dans aucun {@code toString} — demandes,
 * réponses, vues, lignes JPA — et ne peut donc pas fuir vers un journal ; invariant du résumé d'alertes publié par {@code decision}.
 */
class MasquageAnnotationTest {

    private static final String CLINIQUE = "Insuffisance rénale aiguë";

    static Stream<Object> porteursDAnnotation() {
        UUID id = UUID.randomUUID();
        return Stream.of(new InscriptionUsagerListeDemande(id, CLINIQUE, false), new ModificationUsagerListeDemande(CLINIQUE, true),
                new EntreeListeReponse(id, false, CLINIQUE, 1), new UsagerListeReponse.EntreeUsagerListeReponse(1, CLINIQUE, Instant.EPOCH),
                new UsagerListeVue.EntreeVue(1, Optional.of(CLINIQUE), Instant.EPOCH),
                new EntreeListeJpa.Ligne(id, id, id, false, CLINIQUE, new ListeTravailJpa.Revision(0, "sujet", Instant.EPOCH)));
    }

    @ParameterizedTest
    @MethodSource("porteursDAnnotation")
    void doitMasquerLAnnotationDansToString(Object porteur) {
        // Act
        String texte = porteur.toString();

        // Assert
        assertThat(texte).doesNotContain("rénale").contains("***");
    }

    @Test
    void doitNommerLeResponsableEtLInstantDuSuiviDUnUsagerDeListe() {
        // Act
        UsagerListeReponse.SuiviUsagerListeReponse suivi = new UsagerListeReponse.SuiviUsagerListeReponse("Dre Collègue", Instant.EPOCH);

        // Assert
        assertThat(suivi.responsable()).isEqualTo("Dre Collègue");
        assertThat(suivi.depuis()).isEqualTo(Instant.EPOCH);
    }

    @Test
    void doitRefuserUnResumeDAlertesIncoherent() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ResumeAlertesVue(1, 2, "P1", 1));
    }
}
