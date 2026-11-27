package ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.identite.application.port.PermissionsConnues;
import ca.vinaitsolution.vinamedic.identite.application.requete.ListerPermissionsConnuesRequete;

import java.util.List;

/** Permissions attribuables par un rôle, triées (catalogue déclaré par les modules, borné par construction). */
public class ListerPermissionsConnuesGestionnaire {

    private final PermissionsConnues permissions;

    public ListerPermissionsConnuesGestionnaire(PermissionsConnues permissions) {
        this.permissions = permissions;
    }

    @ReferentielBorne
    public List<String> traiter(ListerPermissionsConnuesRequete requete) {
        return permissions.connues().stream().sorted().toList();
    }
}
