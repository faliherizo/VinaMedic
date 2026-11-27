package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.InvitationRattachement;

import java.util.Optional;

public interface InvitationRepository {

    /** Remplace l'invitation précédente du compte, s'il y en avait une. */
    void ajouter(InvitationRattachement invitation);

    Optional<InvitationRattachement> parEmpreinte(LocataireId locataire, String empreinte);

    /** Consomme l'invitation ; faux si elle l'a déjà été (usage unique, même en concurrence). */
    boolean consommer(InvitationRattachement invitation);
}
