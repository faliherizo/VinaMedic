package ca.vinaitsolution.vinamedic.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinamedic.audit.domaine.port.JournalConfigurationRepository;
import ca.vinaitsolution.vinamedic.audit.domaine.valeur.TeteChaine;
import ca.vinaitsolution.vinamedic.audit.infrastructure.persistance.depot.EntreeJournalConfigurationDepot;
import ca.vinaitsolution.vinamedic.audit.infrastructure.persistance.depot.TeteJournalConfigurationDepot;
import ca.vinaitsolution.vinamedic.audit.infrastructure.persistance.mappeur.AuditPersistanceMappeur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Journal de configuration sur Spring Data JPA (ADR 0009) : tête verrouillée `FOR UPDATE`, entrée insérée, tête avancée, dans
 * la transaction de la commande journalisée (propagation `MANDATORY` : jamais d'écriture hors de cette transaction).
 */
@Repository
public class JournalConfigurationRepositoryAdaptateur implements JournalConfigurationRepository {

    private final TeteJournalConfigurationDepot tetes;
    private final EntreeJournalConfigurationDepot entrees;
    private final PorteeLocataire portee;
    private final AuditPersistanceMappeur mappeur;

    public JournalConfigurationRepositoryAdaptateur(TeteJournalConfigurationDepot tetes, EntreeJournalConfigurationDepot entrees,
                                                    PorteeLocataire portee, AuditPersistanceMappeur mappeur) {
        this.tetes = tetes;
        this.entrees = entrees;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public TeteChaine verrouillerTete(LocataireId locataire) {
        portee.appliquer(locataire);
        tetes.initialiser(locataire.valeur(), TeteChaine.INITIALE.empreinte());
        return tetes.verrouiller(locataire.valeur()).map(tete -> new TeteChaine(tete.rang(), tete.empreinte())).orElseThrow();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int derniereVersion(LocataireId locataire, String famille, String objet) {
        portee.appliquer(locataire);
        return entrees.derniereVersion(locataire.valeur(), famille, objet);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void ajouter(EntreeJournalConfiguration entree) {
        portee.appliquer(entree.locataire());
        entrees.save(mappeur.versJpa(entree));
        tetes.verrouiller(entree.locataire().valeur()).orElseThrow().avancer(entree.rang(), entree.chainage().empreinte());
    }
}
