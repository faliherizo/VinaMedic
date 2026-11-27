package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Role;
import ca.vinaitsolution.vinamedic.identite.domaine.exception.CodeRoleDejaUtilise;
import ca.vinaitsolution.vinamedic.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.RoleDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.mappeur.IdentitePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant : {@link PorteeLocataire} avant tout appel, dans la même
 * transaction ; {@code persist} + {@code flush} pour traduire la violation d'unicité ici même.
 */
@Repository
public class RoleRepositoryAdaptateur implements RoleRepository {

    private final RoleDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public RoleRepositoryAdaptateur(RoleDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Role role) {
        portee.appliquer(role.locataire());
        try {
            entites.persist(IdentitePersistanceMappeur.enregistrement(role));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, CodeRoleDejaUtilise::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Role> charger(LocataireId locataire, RoleId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(IdentitePersistanceMappeur::role);
    }
}
