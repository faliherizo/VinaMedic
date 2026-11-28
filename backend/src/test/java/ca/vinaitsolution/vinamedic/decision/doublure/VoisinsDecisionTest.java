package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.time.LocalDate;

/** Contrat des voisins du dépistage contre les doublures en mémoire. */
class VoisinsDecisionTest implements VoisinsDepistageContrat {

    @Override
    public LocalDate aujourdhui() {
        return DecisionFabrique.AUJOURDHUI;
    }

    @Override
    public EchellePriorites echelleDesignee(LocataireId locataire) {
        return new VoisinsDecision();
    }

    @Override
    public EchellePriorites echelleNonDesignee(LocataireId locataire) {
        return new VoisinsDecision().sansEchelle();
    }

    @Override
    public ContexteClinique meroQuotidien(LocataireId locataire, PatientRef patient, LocalDate du) {
        return new VoisinsDecision().prises(patient, DecisionFabrique.quotidiennes("MERO", "IV", du, aujourdhui()));
    }
}
