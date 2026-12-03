package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.DepotNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.ModeleNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.NoteLecture;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.DepotNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique;
import ca.vinaitsolution.vinamedic.intervention.doublure.NotesContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des ports des notes contre Spring Data JPA, SQL et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class NotesAdaptateursTest extends IntegrationPostgres implements NotesContrat {

    @Autowired
    private ModeleNoteRepository modeles;

    @Autowired
    private NoteRepository notes;

    @Autowired
    private ParametresNotesRepository parametres;

    @Autowired
    private ModeleNoteLecture lectureModeles;

    @Autowired
    private NoteLecture lectureNotes;

    @Autowired
    private InterventionRepository interventions;

    @Override
    public ModeleNoteRepository modeles() {
        return modeles;
    }

    @Override
    public NoteRepository notes() {
        return notes;
    }

    @Override
    public ParametresNotesRepository parametres() {
        return parametres;
    }

    @Override
    public ModeleNoteLecture lectureModeles() {
        return lectureModeles;
    }

    @Override
    public NoteLecture lectureNotes() {
        return lectureNotes;
    }

    @Override
    public Rattachement intervention(LocataireId locataire) {
        Intervention intervention = InterventionFabrique.consignee(locataire);
        interventions.ajouter(intervention);
        return new Rattachement(intervention.id(), intervention.identite().patient());
    }

    @Autowired
    private DepotNoteRepository depots;

    @Autowired
    private DepotNoteLecture lectureDepots;

    @Override
    public DepotNoteRepository depots() {
        return depots;
    }

    @Override
    public DepotNoteLecture lectureDepots() {
        return lectureDepots;
    }
}
