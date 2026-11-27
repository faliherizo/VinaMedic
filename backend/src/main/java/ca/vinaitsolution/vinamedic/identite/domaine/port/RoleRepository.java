package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Role;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.RoleId;

import java.util.Optional;

public interface RoleRepository {

    /** @throws ca.vinaitsolution.vinamedic.identite.domaine.exception.CodeRoleDejaUtilise si le code est pris dans le tenant */
    void ajouter(Role role);

    Optional<Role> charger(LocataireId locataire, RoleId id);
}
