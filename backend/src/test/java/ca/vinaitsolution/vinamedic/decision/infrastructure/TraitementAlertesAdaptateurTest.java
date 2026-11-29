package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.TraiterAlerteGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.doublure.TraitementAlertesContrat;
import ca.vinaitsolution.vinamedic.decision.infrastructure.publication.adaptateur.TraitementAlertesAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.securite.PermissionTraiterAlertes;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Contrat de {@code TraitementAlertes} contre l'adaptateur publié câblé par Spring (permission lue au contexte de sécurité),
 * Spring Data JPA et PostgreSQL réel (rôle applicatif, RLS).
 */
class TraitementAlertesAdaptateurTest extends IntegrationPostgres implements TraitementAlertesContrat {

    @Autowired
    private TraiterAlerteGestionnaire gestionnaire;

    @BeforeEach
    void autoriser() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("pharmacienne", "",
                "decision.alertes.traiter"));
    }

    @AfterEach
    void oublier() {
        SecurityContextHolder.clearContext();
    }

    @Override
    public TraitementAlertes sansPermission() {
        return new TraitementAlertesAdaptateur(gestionnaire, new PermissionTraiterAlertes()) {
            @Override
            public void traiter(LocataireId locataire, String alerteId, String patientId, Modification modification) {
                SecurityContextHolder.clearContext();
                super.traiter(locataire, alerteId, patientId, modification);
            }
        };
    }

    @Autowired
    private TraitementAlertes traitement;

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    @Autowired
    private PlatformTransactionManager transactions;

    @Override
    public TraitementAlertes traitement() {
        return traitement;
    }

    @Override
    public RegleRepository regles() {
        return regles;
    }

    @Override
    public AlerteRepository alertes() {
        return alertes;
    }

    @Override
    public <T> T enTransaction(Supplier<T> traitement) {
        return new TransactionTemplate(transactions).execute(etat -> traitement.get());
    }
}
