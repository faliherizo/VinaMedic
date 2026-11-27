package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.DelaiInactivite;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des paramètres de session, exécuté contre la doublure et contre PostgreSQL (ADR 0009). */
public interface ParametresSessionContrat {

    ParametresSessionRepository parametres();

    @Test
    default void doitRelireEtRemplacerLesParametresDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        parametres().enregistrer(new ParametresSession(locataire, new DelaiInactivite(15)));

        // Act
        parametres().enregistrer(new ParametresSession(locataire, new DelaiInactivite(45)));

        // Assert
        assertThat(parametres().charger(locataire)).contains(new ParametresSession(locataire, new DelaiInactivite(45)));
        assertThat(parametres().charger(new LocataireId(UUID.randomUUID()))).isEmpty();
    }
}
