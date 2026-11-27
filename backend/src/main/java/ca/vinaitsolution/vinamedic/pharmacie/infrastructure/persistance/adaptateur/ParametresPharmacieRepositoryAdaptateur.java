package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.ParametresPharmacieDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.ParametresPharmacieJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmaciePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ParametresPharmacieRepositoryAdaptateur implements ParametresPharmacieRepository {

    private final ParametresPharmacieDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresPharmacieRepositoryAdaptateur(ParametresPharmacieDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ParametresPharmacie charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findById(locataire.valeur()).map(PharmaciePersistanceMappeur::parametres)
                .orElseGet(() -> ParametresPharmacie.initiaux(locataire));
    }

    /** {@code merge} après création idempotente de la ligne : insère la première désignation du tenant, remplace les suivantes. */
    @Override
    @Transactional
    public void enregistrer(ParametresPharmacie parametres) {
        portee.appliquer(parametres.locataire());
        depot.initialiser(parametres.locataire().valeur());
        entites.merge(new ParametresPharmacieJpa(parametres));
    }
}
