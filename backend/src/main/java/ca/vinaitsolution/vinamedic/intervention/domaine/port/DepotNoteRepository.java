package ca.vinaitsolution.vinamedic.intervention.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

import java.util.List;
import java.util.Optional;

/** Boîte d'envoi des dépôts de notes (VM-13c, ADR 0060), dans le tenant. */
public interface DepotNoteRepository {

    void ajouter(DepotNote depot);

    void mettreAJour(DepotNote depot);

    /** Le dépôt du tenant ; {@code DepotIntrouvable} sinon (404). */
    DepotNote charger(LocataireId locataire, DepotId id);

    /** Dépôt le plus récent d'une note (la version déposée la plus haute), s'il y en a. */
    Optional<DepotNote> dernier(LocataireId locataire, NoteId note);

    /** Dépôts HL7 en attente, les plus anciens d'abord, au plus {@code limite}, verrouillés pour ce passage (sautés s'ils le sont déjà). */
    List<DepotNote> aEnvoyer(LocataireId locataire, int limite);
}
