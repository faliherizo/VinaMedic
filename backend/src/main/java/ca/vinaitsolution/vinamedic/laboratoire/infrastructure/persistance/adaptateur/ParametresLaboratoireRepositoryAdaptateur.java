package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.depot.ParametresLaboratoireDepot;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa.ParametresLaboratoireJpa;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.mappeur.LaboratoirePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ParametresLaboratoireRepositoryAdaptateur implements ParametresLaboratoireRepository {

    private final ParametresLaboratoireDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresLaboratoireRepositoryAdaptateur(ParametresLaboratoireDepot depot, EntityManager entites,
                                                     PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresLaboratoire charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findById(locataire.valeur()).map(LaboratoirePersistanceMappeur::parametres)
                .orElseGet(() -> ParametresLaboratoire.initiaux(locataire));
    }

    /** {@code merge} : insère la première désignation du tenant, remplace les suivantes. */
    @Override
    @Transactional
    public void enregistrer(ParametresLaboratoire parametres) {
        portee.appliquer(parametres.locataire());
        depot.initialiser(parametres.locataire().valeur());
        entites.merge(new ParametresLaboratoireJpa(parametres));
    }
}
