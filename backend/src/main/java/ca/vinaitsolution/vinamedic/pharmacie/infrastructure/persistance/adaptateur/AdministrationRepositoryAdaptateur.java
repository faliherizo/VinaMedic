package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CorrectionConcurrente;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.AdministrationDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AdministrationJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.AdministrationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Historique des administrations (Spring Data JPA, ADR 0009) en ajout seul : {@code persist} et lecture, rien d'autre ; le rôle
 * applicatif n'a d'ailleurs que {@code SELECT, INSERT} (ADR 0042). Une clôture déjà posée devient {@link CorrectionConcurrente}.
 */
@Repository
public class AdministrationRepositoryAdaptateur implements AdministrationRepository {

    @PersistenceContext
    private EntityManager entites;
    private final AdministrationDepot depot;
    private final PorteeLocataire portee;

    public AdministrationRepositoryAdaptateur(AdministrationDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Administration> enVigueur(LocataireId locataire, String systemeSource, String identifiantSource) {
        portee.appliquer(locataire);
        return depot.enVigueur(locataire.valeur(), systemeSource, identifiantSource)
                .map(AdministrationPersistanceMappeur::administration);
    }

    @Override
    @Transactional
    public void ajouter(Administration administration) {
        portee.appliquer(administration.locataire());
        try {
            entites.persist(new AdministrationJpa(administration));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CorrectionConcurrente::new);
        }
    }
}
