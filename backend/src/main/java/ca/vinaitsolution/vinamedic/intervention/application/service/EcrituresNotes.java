package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

import java.time.Instant;
import java.util.Objects;

/** Chargement et écriture d'une note, ses événements d'audit dans la même transaction (EF-34). */
public final class EcrituresNotes {

    private final NoteRepository notes;
    private final PublicateurEvenements publicateur;
    private final Horloge horloge;
    private final UniteDeTravail unite;

    public EcrituresNotes(NoteRepository notes, PublicateurEvenements publicateur, Horloge horloge, UniteDeTravail unite) {
        this.notes = Objects.requireNonNull(notes, "notes");
        this.publicateur = Objects.requireNonNull(publicateur, "publicateur");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.unite = Objects.requireNonNull(unite, "unite");
    }

    public Instant maintenant() {
        return horloge.maintenant();
    }

    /** La note du tenant ; une note d'un autre tenant est introuvable (404). */
    public NoteEvolutive charger(LocataireId locataire, NoteId id) {
        return notes.parId(locataire, id).orElseThrow(NoteIntrouvable::new);
    }

    public void ajouter(NoteEvolutive note) {
        unite.executer(() -> {
            notes.ajouter(note);
            note.evenements().forEach(publicateur::publier);
            return note;
        });
    }

    public void enregistrer(NoteEvolutive note) {
        unite.executer(() -> {
            notes.enregistrer(note);
            note.evenements().forEach(publicateur::publier);
            return note;
        });
    }
}
