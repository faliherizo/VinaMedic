package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.CorrespondanceGroupe;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CorrespondanceGroupeId;

import java.util.List;

/** Correspondances groupe d'annuaire → rôle du tenant (EF-31). */
public interface CorrespondanceGroupeRepository {

    /** Plafond des correspondances d'un tenant, toutes lues à chaque connexion par l'annuaire. */
    int PLAFOND = 500;

    /** @throws ca.vinaitsolution.vinamedic.identite.domaine.exception.CorrespondanceExistante si ce groupe donne déjà ce rôle */
    void ajouter(CorrespondanceGroupe correspondance);

    /** Retire la correspondance ; faux si le tenant n'en a aucune de cet identifiant. */
    boolean retirer(LocataireId locataire, CorrespondanceGroupeId id);

    /** Toutes les correspondances du tenant, {@value #PLAFOND} au plus. */
    List<CorrespondanceGroupe> correspondances(LocataireId locataire);
}
