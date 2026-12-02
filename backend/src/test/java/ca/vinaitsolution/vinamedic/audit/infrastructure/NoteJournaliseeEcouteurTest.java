package ca.vinaitsolution.vinamedic.audit.infrastructure;

import ca.vinaitsolution.vinamedic.audit.infrastructure.evenement.NoteJournaliseeEcouteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteJournalisee;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Piste d'audit des notes : une nature inconnue est refusée avant toute consignation (les natures connues : NotesControllerTest). */
class NoteJournaliseeEcouteurTest {

    @Test
    void doitRefuserUneNatureInconnue() {
        // Arrange
        NoteJournaliseeEcouteur ecouteur = new NoteJournaliseeEcouteur(null);
        NoteJournalisee evenement = new NoteJournalisee(new LocataireId(UUID.randomUUID()), new Acteur("pharmacienne"), UUID.randomUUID(),
                UUID.randomUUID(), "SUPPRIMEE");

        // Act & Assert
        assertThatThrownBy(() -> ecouteur.consigner(evenement)).isInstanceOf(IllegalArgumentException.class);
    }
}
