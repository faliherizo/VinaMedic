package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.DepotNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.ModeleNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.NoteLecture;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;

import java.util.UUID;

/** Contrat des ports des notes contre la doublure en mémoire. */
class NotesMemoireTest implements NotesContrat {

    private final NotesMemoire memoire = new NotesMemoire();

    @Override
    public ModeleNoteRepository modeles() {
        return memoire;
    }

    @Override
    public NoteRepository notes() {
        return memoire;
    }

    @Override
    public ParametresNotesRepository parametres() {
        return memoire;
    }

    @Override
    public ModeleNoteLecture lectureModeles() {
        return memoire.lectureModeles();
    }

    @Override
    public NoteLecture lectureNotes() {
        return memoire.lectureNotes();
    }

    @Override
    public Rattachement intervention(LocataireId locataire) {
        return new Rattachement(new InterventionId(UUID.randomUUID()), new PatientRef(UUID.randomUUID()));
    }

    private final DepotsMemoire depots = new DepotsMemoire();

    @Override
    public DepotNoteRepository depots() {
        return depots;
    }

    @Override
    public DepotNoteLecture lectureDepots() {
        return depots;
    }
}
