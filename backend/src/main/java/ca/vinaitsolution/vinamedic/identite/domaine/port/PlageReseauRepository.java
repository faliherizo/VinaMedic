package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PlageReseauId;

import java.util.List;

/** Plages réseau internes du tenant (EF-33) : hors de celles-ci, le second facteur est exigé. */
public interface PlageReseauRepository {

    /** Plafond des plages d'un tenant, toutes lues à chaque connexion. */
    int PLAFOND = 200;

    /** @throws ca.vinaitsolution.vinamedic.identite.domaine.exception.PlageExistante si la plage est déjà déclarée */
    void ajouter(PlageReseauInterne plage);

    boolean retirer(LocataireId locataire, PlageReseauId id);

    /** Toutes les plages du tenant, {@value #PLAFOND} au plus. */
    List<PlageReseauInterne> plages(LocataireId locataire);
}
