package ca.vinaitsolution.vinamedic.suivi.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.service.EcritureSuivi;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.COLLEGUE;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.suivi.doublure.SuiviFabrique.PHARMACIENNE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * CA-7 contre PostgreSQL réel : l'écriture du suivi et sa journalisation partagent l'unité de travail (ADR 0012) ; si la
 * journalisation échoue, rien n'est écrit (ni prise en charge, ni transfert).
 */
class EcritureSuiviTransactionTest extends IntegrationPostgres {

    @Autowired
    private SuiviUsagerRepository suivis;

    @Autowired
    private UniteDeTravail unite;

    @Test
    void doitAnnulerLaPriseEnChargeQuandLaJournalisationEchoue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UsagerRef usager = new UsagerRef(UUID.randomUUID());
        SuiviUsager.Changement changement = SuiviUsager.prendreEnCharge(locataire, usager, PHARMACIENNE,
                new ActionDatee(PHARMACIENNE, MAINTENANT));
        EcritureSuivi ecriture = new EcritureSuivi(suivis, unite, evenement -> {
            throw new IllegalStateException("journal indisponible");
        });

        // Act
        Throwable refus = catchThrowable(() -> ecriture.appliquer(changement, Optional.empty()));

        // Assert
        assertThat(refus).isInstanceOf(IllegalStateException.class);
        assertThat(suivis.parUsager(locataire, usager)).isEmpty();
    }

    @Test
    void doitAnnulerLeTransfertQuandLaJournalisationEchoue() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UsagerRef usager = new UsagerRef(UUID.randomUUID());
        SuiviUsager suivi = SuiviUsager.prendreEnCharge(locataire, usager, PHARMACIENNE, new ActionDatee(PHARMACIENNE, MAINTENANT)).suivi();
        suivis.ajouter(suivi);
        SuiviUsager.Changement transfert = suivi.transferer(COLLEGUE, new ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification(
                suivi.revision().version(), PHARMACIENNE, MAINTENANT.plusSeconds(60)));
        EcritureSuivi ecriture = new EcritureSuivi(suivis, unite, evenement -> {
            throw new IllegalStateException("journal indisponible");
        });

        // Act
        Throwable refus = catchThrowable(() -> ecriture.appliquer(transfert, Optional.of(suivi.revision().version())));

        // Assert
        assertThat(refus).isInstanceOf(IllegalStateException.class);
        assertThat(suivis.parUsager(locataire, usager)).map(SuiviUsager::responsable).contains(PHARMACIENNE);
    }
}
