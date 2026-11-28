package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class IntegrationMemoireTest implements IntegrationRepositoryContrat {

    private final IntegrationMemoire memoire = new IntegrationMemoire();

    @Override
    public ConnecteurRepository connecteurs() {
        return memoire;
    }

    @Override
    public MessageRepository messages() {
        return memoire;
    }

    @Override
    public QuarantaineRepository quarantaine() {
        return memoire;
    }

    @Test
    void doitAnnulerLaTraceReserveeEtLeContenuConserveQuandLUniteDeTravailEstRefusee() {
        // Arrange
        Connecteur connecteur = IntegrationFabrique.connecteur(new LocataireId(UUID.randomUUID()), "GESPHARX-U1", UUID.randomUUID());
        MessageEntrant recu = IntegrationFabrique.message(connecteur, "U-1", StatutMessage.RECU);

        // Act
        Throwable refus = catchThrowable(() -> memoire.executer(() -> {
            memoire.reserver(recu);
            memoire.conserver(recu.locataire(), recu.id(), "MSH|^~\\&|GESPHARX");
            throw new IllegalStateException("refus");
        }));

        // Assert
        assertThat(refus).isInstanceOf(IllegalStateException.class);
        assertThat(memoire.parControle(connecteur.locataire(), connecteur.id(), "U-1")).isEmpty();
        assertThat(memoire.contenu(recu.locataire(), recu.id())).isEmpty();
    }

    @Test
    void doitConserverLaTraceReserveeQuandLUniteDeTravailAboutit() {
        // Arrange
        Connecteur connecteur = IntegrationFabrique.connecteur(new LocataireId(UUID.randomUUID()), "GESPHARX-U2", UUID.randomUUID());
        MessageEntrant recu = IntegrationFabrique.message(connecteur, "U-2", StatutMessage.RECU);

        // Act
        memoire.executer(() -> memoire.reserver(recu));

        // Assert
        assertThat(memoire.parControle(connecteur.locataire(), connecteur.id(), "U-2")).contains(recu);
    }
}
