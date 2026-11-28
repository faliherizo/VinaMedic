package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.ContexteClinique;
import ca.vinaitsolution.vinamedic.decision.application.port.EchellePriorites;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDepistageContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

/**
 * Contrat des voisins du dépistage contre les adaptateurs réels : échelle lue au référentiel (catalogue désigné), contexte lu par
 * les ports publiés de la pharmacie et de la microbiologie, sur PostgreSQL réel.
 */
class VoisinsDepistageAdaptateursTest extends IntegrationPostgres implements VoisinsDepistageContrat {

    @Autowired
    private EchellePriorites echelle;

    @Autowired
    private ContexteClinique contexte;

    @Override
    public LocalDate aujourdhui() {
        return DonneesCliniquesEssai.AUJOURDHUI;
    }

    @Override
    public EchellePriorites echelleDesignee(LocataireId locataire) {
        new DonneesCliniquesEssai(locataire.valeur()).echelle();
        return echelle;
    }

    @Override
    public EchellePriorites echelleNonDesignee(LocataireId locataire) {
        return echelle;
    }

    @Override
    public ContexteClinique meroQuotidien(LocataireId locataire, PatientRef patient, LocalDate du) {
        DonneesCliniquesEssai donnees = new DonneesCliniquesEssai(locataire.valeur());
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", aujourdhui().minusDays(30), null);
        donnees.administrations(patient.valeur(), mero, du, aujourdhui());
        return contexte;
    }
}
