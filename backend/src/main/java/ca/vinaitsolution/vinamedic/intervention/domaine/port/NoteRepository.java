package ca.vinaitsolution.vinamedic.intervention.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

import java.util.Optional;

/** Notes évolutives du tenant (VM-13) : versions et signatures en ajout seul. */
public interface NoteRepository {

    /** @throws ca.vinaitsolution.vinamedic.intervention.domaine.exception.NotesCompletes l'intervention compte déjà {@value NoteEvolutive#NOTES_PAR_INTERVENTION} notes */
    void ajouter(NoteEvolutive note);

    /**
     * Ajoute les versions et signatures nouvelles et avance la révision.
     *
     * @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente la version enregistrée n'est plus celle lue
     */
    void enregistrer(NoteEvolutive note);

    Optional<NoteEvolutive> parId(LocataireId locataire, NoteId id);
}
