package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.doublure.CataloguesInterventionContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/** Contrat de {@code CataloguesIntervention} contre l'adaptateur des ports publiés du référentiel, sur PostgreSQL réel. */
class CataloguesInterventionAdaptateurTest extends IntegrationPostgres implements CataloguesInterventionContrat {

    @Autowired
    private CataloguesIntervention catalogues;

    @Autowired
    private PlatformTransactionManager transactions;

    @Override
    public CataloguesIntervention catalogues() {
        return new CataloguesIntervention() {
            @Override
            public boolean sontDesignes(LocataireId locataire) {
                return Boolean.TRUE.equals(new TransactionTemplate(transactions).execute(etat -> catalogues.sontDesignes(locataire)));
            }

            @Override
            public List<ValeurInterventionVue> types(LocataireId locataire) {
                return new TransactionTemplate(transactions).execute(etat -> catalogues.types(locataire));
            }

            @Override
            public List<ValeurInterventionVue> resultats(LocataireId locataire) {
                return new TransactionTemplate(transactions).execute(etat -> catalogues.resultats(locataire));
            }
        };
    }

    @Override
    public void designer(LocataireId locataire) {
        new DonneesInterventionEssai(proprietaire(), locataire.valeur()).catalogues();
    }
}
