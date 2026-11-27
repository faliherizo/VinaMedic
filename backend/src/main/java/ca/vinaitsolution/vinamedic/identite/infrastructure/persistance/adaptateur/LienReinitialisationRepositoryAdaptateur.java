package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinamedic.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.LienReinitialisationDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.LienReinitialisationJpa;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.mappeur.ConnexionLocaleMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Liens de réinitialisation (empreinte seule) sur Spring Data JPA, dans la portée du tenant ; consommation par suppression. */
@Repository
public class LienReinitialisationRepositoryAdaptateur implements LienReinitialisationRepository {

    private final LienReinitialisationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public LienReinitialisationRepositoryAdaptateur(LienReinitialisationDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void remplacer(LienReinitialisation lien) {
        portee.appliquer(lien.locataire());
        depot.retirerDuCompte(lien.locataire().valeur(), lien.utilisateur().valeur());
        entites.persist(new LienReinitialisationJpa(lien));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LienReinitialisation> parEmpreinte(LocataireId locataire, String empreinte) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndEmpreinte(locataire.valeur(), empreinte).map(ConnexionLocaleMappeur::lien);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LienReinitialisation> duCompte(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur()).map(ConnexionLocaleMappeur::lien);
    }

    @Override
    @Transactional
    public boolean consommer(LienReinitialisation lien) {
        portee.appliquer(lien.locataire());
        return depot.consommer(lien.locataire().valeur(), lien.empreinte()) == 1;
    }
}
