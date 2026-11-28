package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.SituationCle;
import ca.vinaitsolution.vinamedic.decision.domaine.service.ArbitrageAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.emission;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;

/** Dédoublonnage (EF-11, ADR 0048) : une alerte ouverte par usager × règle, délai de réarmement après clôture. */
class ArbitrageAlertesTest {

    private final CleAlerte cle = new CleAlerte(new LocataireId(UUID.randomUUID()), new PatientRef(UUID.randomUUID()),
            new RegleId(UUID.randomUUID()));
    private final Alerte.Identite nouvelle = new Alerte.Identite(new AlerteId(UUID.randomUUID()), cle);

    private ArbitrageAlertes.Constat constat(LocalDate jour) {
        return new ArbitrageAlertes.Constat(nouvelle, emission("MERO"), 7, jour, MAINTENANT);
    }

    @Test
    void doitEmettreUneAlerteSurUneCleVierge() {
        // Act
        ArbitrageAlertes.Issue issue = ArbitrageAlertes.arbitrer(SituationCle.VIERGE, constat(AUJOURDHUI));

        // Assert
        assertThat(issue).isInstanceOfSatisfying(ArbitrageAlertes.Emise.class, emise -> assertThat(emise.alerte().id())
                .isEqualTo(nouvelle.id()));
    }

    @Test
    void doitActualiserLAlerteOuverteSansLaDupliquer() {
        // Arrange
        Alerte ouverte = Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), cle), emission("MERO"),
                AUJOURDHUI.minusDays(2), MAINTENANT);

        // Act
        ArbitrageAlertes.Issue issue = ArbitrageAlertes.arbitrer(new SituationCle(Optional.of(ouverte), Optional.empty()),
                constat(AUJOURDHUI));

        // Assert
        assertThat(issue).isEqualTo(new ArbitrageAlertes.Actualisee(ouverte, false));
    }

    @Test
    void doitSignalerLeRearmementDUneAlerteReporteeEchue() {
        // Arrange
        Alerte reportee = Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), cle), emission("MERO"),
                AUJOURDHUI.minusDays(2), MAINTENANT);
        reportee.reporter(AUJOURDHUI, AUJOURDHUI.minusDays(2), modification(reportee, REDACTEUR));

        // Act
        ArbitrageAlertes.Issue issue = ArbitrageAlertes.arbitrer(new SituationCle(Optional.of(reportee), Optional.empty()),
                constat(AUJOURDHUI));

        // Assert
        assertThat(issue).isEqualTo(new ArbitrageAlertes.Actualisee(reportee, true));
    }

    @Test
    void doitTaireLeConstatPendantLeDelaiDeReamementApresUneCloture() {
        // Act
        ArbitrageAlertes.Issue issue = ArbitrageAlertes.arbitrer(new SituationCle(Optional.empty(),
                Optional.of(AUJOURDHUI.minusDays(6))), constat(AUJOURDHUI));

        // Assert
        assertThat(issue).isInstanceOf(ArbitrageAlertes.Ignoree.class);
    }

    @Test
    void doitEmettreDeNouveauUneFoisLeDelaiEcoule() {
        // Act
        ArbitrageAlertes.Issue issue = ArbitrageAlertes.arbitrer(new SituationCle(Optional.empty(),
                Optional.of(AUJOURDHUI.minusDays(7))), constat(AUJOURDHUI));

        // Assert
        assertThat(issue).isInstanceOf(ArbitrageAlertes.Emise.class);
    }
}
