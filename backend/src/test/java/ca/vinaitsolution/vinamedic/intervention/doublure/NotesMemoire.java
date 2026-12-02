package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.ModeleNoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.port.NoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.AuteurVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ModeleNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleDejaExistant;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleNoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModelesComplets;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.NotesCompletes;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.NoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure en mémoire des ports des notes (VM-13) : mêmes règles observables que les adaptateurs (code unique, bornes de 200 modèles et
 * de 20 notes par intervention, écriture sur la version chargée, isolement du tenant). Les agrégats sont relus par reconstitution,
 * comme depuis la base.
 */
public final class NotesMemoire implements ModeleNoteRepository, NoteRepository, ParametresNotesRepository {

    private final Map<ModeleNoteId, ModeleNote> modeles = new LinkedHashMap<>();
    private final Map<NoteId, NoteEvolutive> notes = new LinkedHashMap<>();
    private final Map<LocataireId, ParametresNotes> parametres = new HashMap<>();

    @Override
    public void ajouter(ModeleNote modele) {
        LocataireId locataire = modele.identite().locataire();
        if (modeles.values().stream().filter(autre -> autre.identite().locataire().equals(locataire)).count()
                >= ModeleNote.MODELES_MAXIMAUX) {
            throw new ModelesComplets();
        }
        if (modeles.values().stream().anyMatch(autre -> autre.identite().locataire().equals(locataire)
                && autre.identite().code().equals(modele.identite().code()))) {
            throw new ModeleDejaExistant();
        }
        modeles.put(modele.identite().id(), copie(modele));
    }

    @Override
    public void enregistrer(ModeleNote modele) {
        ModeleNote enregistre = Optional.ofNullable(modeles.get(modele.identite().id())).orElseThrow(ModeleNoteIntrouvable::new);
        if (!enregistre.revision().version().equals(modele.versionChargee())) {
            throw enregistre.revision().concurrente();
        }
        modeles.put(modele.identite().id(), copie(modele));
    }

    @Override
    public Optional<ModeleNote> parId(LocataireId locataire, ModeleNoteId id) {
        return Optional.ofNullable(modeles.get(id)).filter(modele -> modele.identite().locataire().equals(locataire)).map(NotesMemoire::copie);
    }

    @Override
    public void ajouter(NoteEvolutive note) {
        InterventionId intervention = note.identite().intervention();
        if (notes.values().stream().filter(autre -> autre.identite().intervention().equals(intervention)).count()
                >= NoteEvolutive.NOTES_PAR_INTERVENTION) {
            throw new NotesCompletes();
        }
        notes.put(note.identite().id(), copie(note));
    }

    @Override
    public void enregistrer(NoteEvolutive note) {
        NoteEvolutive enregistree = Optional.ofNullable(notes.get(note.identite().id())).orElseThrow(NoteIntrouvable::new);
        if (!enregistree.revision().version().equals(note.versionChargee())) {
            throw new ModificationConcurrente(enregistree.revision().auteur().map(auteur -> auteur.sujet()), enregistree.revision().le());
        }
        notes.put(note.identite().id(), copie(note));
    }

    @Override
    public Optional<NoteEvolutive> parId(LocataireId locataire, NoteId id) {
        return Optional.ofNullable(notes.get(id)).filter(note -> note.identite().locataire().equals(locataire)).map(NotesMemoire::copie);
    }

    @Override
    public ParametresNotes lire(LocataireId locataire) {
        return parametres.getOrDefault(locataire, ParametresNotes.AUCUN);
    }

    @Override
    public void enregistrer(LocataireId locataire, ParametresNotes valeur) {
        parametres.put(locataire, valeur);
    }

    /** Lecture des modèles en vues, par code. */
    public ModeleNoteLecture lectureModeles() {
        return new ModeleNoteLecture() {
            @Override
            public List<ModeleNoteVue> lister(LocataireId locataire) {
                return modeles.values().stream().filter(modele -> modele.identite().locataire().equals(locataire))
                        .sorted(Comparator.comparing(modele -> modele.identite().code().valeur())).map(NotesMemoire::vue).toList();
            }

            @Override
            public Optional<ModeleNoteVue> parId(LocataireId locataire, ModeleNoteId id) {
                return NotesMemoire.this.parId(locataire, id).map(NotesMemoire::vue);
            }
        };
    }

    /** Lecture des notes en vues : résumés d'une intervention (plus récente d'abord), détail. */
    public NoteLecture lectureNotes() {
        return new NoteLecture() {
            @Override
            public List<NoteResumeVue> parIntervention(LocataireId locataire, InterventionId intervention) {
                return notes.values().stream().filter(note -> note.identite().locataire().equals(locataire)
                                && note.identite().intervention().equals(intervention))
                        .sorted(Comparator.comparing((NoteEvolutive note) -> note.versions().getFirst().le()).reversed()
                                .thenComparing(note -> note.identite().id().valeur()))
                        .map(NotesMemoire::resume).toList();
            }

            @Override
            public Optional<NoteVue> parId(LocataireId locataire, NoteId id) {
                return NotesMemoire.this.parId(locataire, id).map(NotesMemoire::detail);
            }
        };
    }

    private static ModeleNote copie(ModeleNote modele) {
        return new ModeleNote(modele.identite(), modele.definition(), modele.revision());
    }

    private static NoteEvolutive copie(NoteEvolutive note) {
        return new NoteEvolutive(note.identite(), new NoteEvolutive.Historique(note.versions(), note.signatures()), note.revision());
    }

    private static ModeleNoteVue vue(ModeleNote modele) {
        ModeleNote.Definition definition = modele.definition();
        return new ModeleNoteVue(modele.identite().id().valeur(), modele.identite().code().valeur(), definition.libelles().parLangue(),
                definition.typeDocument().code(), definition.corps().valeur(), definition.estActif(), modele.revision().version().numero());
    }

    private static NoteResumeVue resume(NoteEvolutive note) {
        return new NoteResumeVue(note.identite().id().valeur(), note.identite().modele().valeur(), note.identite().typeDocument().code(),
                note.etat().name(), note.courante().no(), note.courante().le(), note.revision().version().numero());
    }

    private static NoteVue detail(NoteEvolutive note) {
        NoteEvolutive.Identite identite = note.identite();
        return new NoteVue(identite.id().valeur(), identite.intervention().valeur(), identite.patient().valeur(), identite.modele().valeur(),
                identite.typeDocument().code(), note.etat().name(),
                note.versions().stream().map(version -> new NoteVue.VersionVue(version.no(), version.contenu().valeur(),
                        AuteurVue.lu(version.par().sujet()), version.le())).toList(),
                note.signatures().stream().map(signature -> new NoteVue.SignatureVue(signature.version(),
                        AuteurVue.lu(signature.signataire().sujet()), signature.le(), signature.scelle().empreinte(),
                        signature.scelle().algorithme(), signature.scelle().cle())).toList(), note.revision().version().numero());
    }
}
