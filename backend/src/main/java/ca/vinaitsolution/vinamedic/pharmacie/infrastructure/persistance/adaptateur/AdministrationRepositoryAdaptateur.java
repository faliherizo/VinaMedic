package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HistoriqueIncoherent;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.ActionAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.AdministrationDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AdministrationJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.AdministrationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Historique des administrations (Spring Data JPA, ADR 0009) en ajout seul : {@code persist} et lecture, rien d'autre ; le rôle
 * applicatif n'a d'ailleurs que {@code SELECT, INSERT} (ADR 0042). Un second ajout de la même administration ou une clôture déjà
 * posée (unicités en base) devient {@link ReceptionConcurrente}.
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
    public Optional<Administration> enVigueur(LocataireId locataire, OrigineAdministration.CleSource cle) {
        portee.appliquer(locataire);
        List<AdministrationJpa> lignes = depot.enVigueur(locataire.valeur(), cle.connecteur(), cle.identifiant());
        if (lignes.size() > 1) {
            throw new HistoriqueIncoherent();
        }
        return lignes.stream().findFirst().map(AdministrationPersistanceMappeur::administration);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estDejaRecue(LocataireId locataire, OrigineAdministration.CleSource cle) {
        portee.appliquer(locataire);
        return depot.existsByLocataireIdAndConnecteurAndIdentifiantSourceAndAction(locataire.valeur(), cle.connecteur(),
                cle.identifiant(), ActionAdministration.AJOUT.name());
    }

    @Override
    @Transactional
    public void ajouter(Administration administration) {
        portee.appliquer(administration.locataire());
        try {
            entites.persist(new AdministrationJpa(administration));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, ReceptionConcurrente::new);
        }
    }
}
