package ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.CodeConnecteurDejaUtilise;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.depot.ConnecteurDepot;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.jpa.ConnecteurJpa;
import ca.vinaitsolution.vinamedic.integration.infrastructure.persistance.mappeur.IntegrationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. */
@Repository
public class ConnecteurRepositoryAdaptateur implements ConnecteurRepository {

    private final ConnecteurDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ConnecteurRepositoryAdaptateur(ConnecteurDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Connecteur connecteur) {
        portee.appliquer(connecteur.locataire());
        try {
            entites.persist(new ConnecteurJpa(connecteur));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CodeConnecteurDejaUtilise::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Connecteur connecteur) {
        portee.appliquer(connecteur.locataire());
        entites.merge(new ConnecteurJpa(connecteur));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Connecteur> charger(LocataireId locataire, ConnecteurId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(IntegrationPersistanceMappeur::connecteur);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Connecteur> parCode(LocataireId locataire, CodeConnecteur code) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndCode(locataire.valeur(), code.valeur())
                .map(IntegrationPersistanceMappeur::connecteur);
    }
}
