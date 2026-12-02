package ca.vinaitsolution.vinamedic.intervention.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;

/** Paramètres des notes du tenant (VM-13) ; aucun enregistrement : {@link ParametresNotes#AUCUN}. */
public interface ParametresNotesRepository {

    ParametresNotes lire(LocataireId locataire);

    void enregistrer(LocataireId locataire, ParametresNotes parametres);
}
