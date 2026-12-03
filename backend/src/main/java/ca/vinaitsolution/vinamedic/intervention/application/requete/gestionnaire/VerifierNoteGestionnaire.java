package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.intervention.application.port.ScellementNotes;
import ca.vinaitsolution.vinamedic.intervention.application.requete.LireNoteRequete;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.application.service.HabillageNotes;
import ca.vinaitsolution.vinamedic.intervention.application.vue.VerificationNoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VerificationNote;

import java.util.Optional;

/**
 * Vérifie la dernière signature d'une note (EF-15) : l'empreinte de la version signée est recalculée sur son contenu enregistré et le
 * sceau contrôlé. La vérification est un comportement de l'agrégat : elle le relit (ADR 0054), sans rien écrire.
 */
public class VerifierNoteGestionnaire {

    private final NoteRepository notes;
    private final ScellementNotes scellement;
    private final HabillageNotes habillage;

    public VerifierNoteGestionnaire(NoteRepository notes, ScellementNotes scellement, HabillageNotes habillage) {
        this.notes = notes;
        this.scellement = scellement;
        this.habillage = habillage;
    }

    /** Vide : note introuvable dans le tenant. */
    public Optional<VerificationNoteVue> traiter(LireNoteRequete requete) {
        return notes.parId(requete.locataire(), requete.id()).map(note -> verification(requete, note));
    }

    private VerificationNoteVue verification(LireNoteRequete requete, NoteEvolutive note) {
        VerificationNote verification = note.verifier(signee -> scellement.estIntegre(requete.locataire(), signee.formeCanonique(),
                signee.signature().scelle()));
        return new VerificationNoteVue(verification.statut().name(),
                verification.signature().map(signature -> habillage.signature(requete.locataire(), HabillageNotes.vue(signature))));
    }

}
