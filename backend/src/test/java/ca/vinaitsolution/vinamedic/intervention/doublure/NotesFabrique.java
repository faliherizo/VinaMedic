package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ContenuNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CorpsModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.LibellesModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Données d'essai des notes : modèle actif, note générée, scellé fixe. */
public final class NotesFabrique {

    public static final Instant MAINTENANT = Instant.parse("2026-06-15T14:00:00Z");
    public static final Acteur PHARMACIENNE = new Acteur("pharmacienne");
    public static final Acteur MEDECIN = new Acteur("medecin");
    public static final CodeValeur NOTE_ATB = new CodeValeur("NOTE-ATB");
    public static final Scelle SCELLE = new Scelle("c".repeat(64), "c2NlYXU=", "Ed25519", "0123456789abcdef");

    private NotesFabrique() {
    }

    public static ModeleNote.Definition definition(boolean estActif) {
        return new ModeleNote.Definition(new LibellesModele(Map.of("fr-CA", "Révision", "en-CA", "Review")), NOTE_ATB,
                new CorpsModele("Intervention du {{date}} : {{type}}. {{recommandation}} — {{resultat}}"), estActif);
    }

    public static ModeleNote modele(LocataireId locataire, String code) {
        return ModeleNote.creer(new ModeleNote.Identite(new ModeleNoteId(UUID.randomUUID()), locataire, new CodeModele(code)),
                definition(true), PHARMACIENNE, MAINTENANT);
    }

    /** Intervention, usager et modèle auxquels rattacher une note d'essai. */
    public record Cible(InterventionId intervention, PatientRef patient, ModeleNoteId modele) {
    }

    public static NoteEvolutive note(LocataireId locataire, Cible cible, int minutes) {
        return NoteEvolutive.generer(new NoteEvolutive.Identite(new NoteId(UUID.randomUUID()), locataire, cible.intervention(),
                cible.patient(), cible.modele(), NOTE_ATB), new ContenuNote("Texte initial"), PHARMACIENNE, MAINTENANT.plusSeconds(60L * minutes));
    }

    public static Modification modification(NoteEvolutive note, Acteur auteur, int minutes) {
        return new Modification(note.revision().version(), auteur, MAINTENANT.plusSeconds(3600L + 60L * minutes));
    }
}
