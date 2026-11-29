package ca.vinaitsolution.vinamedic.audit.infrastructure;

import ca.vinaitsolution.vinamedic.audit.infrastructure.evenement.InterventionJournaliseeEcouteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.InterventionJournalisee;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** VM-12 : une nature d'entrée inconnue n'est jamais consignée sous une autre (la consignation des trois natures : contrôleur). */
class InterventionJournaliseeEcouteurTest {

    @Test
    void doitRefuserUneNatureInconnue() {
        // Arrange
        InterventionJournaliseeEcouteur ecouteur = new InterventionJournaliseeEcouteur(null);
        InterventionJournalisee evenement = new InterventionJournalisee(new LocataireId(UUID.randomUUID()), new Acteur("a"),
                UUID.randomUUID(), UUID.randomUUID(), "SUPPRESSION");

        // Act & Assert
        assertThatThrownBy(() -> ecouteur.consigner(evenement)).isInstanceOf(IllegalArgumentException.class);
    }
}
