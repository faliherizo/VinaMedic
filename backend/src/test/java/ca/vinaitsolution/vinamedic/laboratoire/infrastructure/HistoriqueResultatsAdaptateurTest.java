package ca.vinaitsolution.vinamedic.laboratoire.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatHistoriqueVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Organismes publiés des résultats (ST-24) contre PostgreSQL réel : version courante, tenant seulement. */
class HistoriqueResultatsAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private ResultatRepository resultats;

    @Autowired
    private HistoriqueResultats historique;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Test
    void doitRendreLesOrganismesDesResultatsDuTenant() {
        // Arrange
        Resultat resultat = LaboratoireFabrique.resultat(locataire, new PatientRef(UUID.randomUUID()), "R-" + UUID.randomUUID());
        resultats.ajouter(resultat);
        UUID inconnu = UUID.randomUUID();

        // Act
        Map<UUID, List<UUID>> organismes = historique.organismes(locataire, Set.of(resultat.id().valeur(), inconnu));

        // Assert
        assertThat(organismes).containsExactly(Map.entry(resultat.id().valeur(), List.of(LaboratoireFabrique.SARM.valeur())));
        assertThat(historique.organismes(new LocataireId(UUID.randomUUID()), Set.of(resultat.id().valeur()))).isEmpty();
    }

    @Test
    void doitRendreLaVersionCouranteDuResultatDeCetteOrigine() {
        // Arrange
        String identifiant = "R-" + UUID.randomUUID();
        Resultat resultat = LaboratoireFabrique.resultat(locataire, new PatientRef(UUID.randomUUID()), identifiant);
        resultats.ajouter(resultat);

        // Act
        Optional<ResultatHistoriqueVue> vue = historique.parOrigine(locataire, resultat.rattachement().origine().systemeSource(),
                identifiant);

        // Assert
        assertThat(vue).hasValueSatisfying(lue -> assertThat(lue.resultat()).isEqualTo(resultat.id().valeur()));
        assertThat(historique.parOrigine(new LocataireId(UUID.randomUUID()), resultat.rattachement().origine().systemeSource(),
                identifiant)).isEmpty();
    }

    @Test
    void doitNeRienLireSansResultatDemande() {
        // Act
        Map<UUID, List<UUID>> organismes = historique.organismes(locataire, Set.of());

        // Assert
        assertThat(organismes).isEmpty();
    }

    @Test
    void doitRendreLaVersionCouranteDesResultatsPrelevesDansLaFenetre() {
        // Arrange
        Resultat resultat = LaboratoireFabrique.resultat(locataire, new PatientRef(UUID.randomUUID()), "R-" + UUID.randomUUID());
        resultats.ajouter(resultat);
        LocalDateTime preleve = LaboratoireFabrique.PRELEVEMENT;

        // Act
        List<ResultatHistoriqueVue> vues = historique.prelevesEntre(locataire, preleve.minusHours(1), preleve.plusHours(1), 10);

        // Assert
        assertThat(vues).singleElement().satisfies(vue -> {
            assertThat(vue.resultat()).isEqualTo(resultat.id().valeur());
            assertThat(vue.typeSpecimen()).isEqualTo(LaboratoireFabrique.HEMOCULTURE.valeur());
            assertThat(vue.organismes()).containsExactly(LaboratoireFabrique.SARM.valeur());
            assertThat(vue.preleveLe()).isEqualTo(preleve);
            assertThat(vue.sejour()).isEmpty();
        });
        assertThat(historique.prelevesEntre(locataire, preleve.plusSeconds(1), preleve.plusHours(1), 10)).isEmpty();
        assertThat(historique.prelevesEntre(new LocataireId(UUID.randomUUID()), preleve.minusHours(1), preleve.plusHours(1), 10)).isEmpty();
    }
}
