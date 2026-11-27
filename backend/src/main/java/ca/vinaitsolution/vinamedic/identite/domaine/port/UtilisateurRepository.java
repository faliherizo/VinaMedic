package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;

public interface UtilisateurRepository {

    /** @throws ca.vinaitsolution.vinamedic.identite.domaine.exception.SujetDejaInscrit si le sujet est déjà inscrit dans le tenant */
    void ajouter(Utilisateur utilisateur);

    void mettreAJour(Utilisateur utilisateur);

    Optional<Utilisateur> charger(LocataireId locataire, UtilisateurId id);

    /** Utilisateur de cet identifiant de connexion dans le tenant (connexion locale, VM-02). */
    Optional<Utilisateur> parSujet(LocataireId locataire, SujetUtilisateur sujet);

    /** Utilisateurs actifs du tenant : ses licences nommées utilisées (MT-10 b). */
    long compterActifs(LocataireId locataire);
}
