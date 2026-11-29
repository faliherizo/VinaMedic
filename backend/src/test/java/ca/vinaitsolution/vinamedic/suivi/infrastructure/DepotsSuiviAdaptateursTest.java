package ca.vinaitsolution.vinamedic.suivi.infrastructure;

import ca.vinaitsolution.vinamedic.suivi.application.port.ListeTravailLecture;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.ListeTravailRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;
import ca.vinaitsolution.vinamedic.suivi.doublure.DepotsSuiviContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des dépôts du module suivi contre Spring Data JPA et PostgreSQL réel (rôle applicatif, RLS forcée). */
class DepotsSuiviAdaptateursTest extends IntegrationPostgres implements DepotsSuiviContrat {

    @Autowired
    private ListeTravailRepository listes;

    @Autowired
    private ListeTravailLecture lecture;

    @Autowired
    private EntreeListeRepository entrees;

    @Autowired
    private SuiviUsagerRepository suivis;

    @Override
    public ListeTravailRepository listes() {
        return listes;
    }

    @Override
    public ListeTravailLecture lecture() {
        return lecture;
    }

    @Override
    public EntreeListeRepository entrees() {
        return entrees;
    }

    @Override
    public SuiviUsagerRepository suivis() {
        return suivis;
    }
}
