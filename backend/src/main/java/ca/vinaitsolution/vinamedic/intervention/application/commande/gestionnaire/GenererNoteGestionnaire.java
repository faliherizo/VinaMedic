package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.intervention.application.commande.GenererNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.application.service.Habillage;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DonneesRendu;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VariableNote;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * Génère une note d'un modèle pour une intervention (EF-14) : le corps du modèle est rendu avec le type, la recommandation, le
 * résultat et la date de l'intervention, libellés dans la langue du rédacteur (à défaut le français, à défaut le code).
 */
public class GenererNoteGestionnaire {

    public static final String MODELE_INCONNU = "intervention.note.modele-inconnu";

    /** Note générée et sa version (ETag). */
    public record Generee(NoteId id, long version) {
    }

    /** Lectures : intervention habillée de ses libellés, modèles. */
    public record Lectures(InterventionLecture interventions, Habillage habillage, ModeleNoteRepository modeles) {
    }

    private final Lectures lectures;
    private final EcrituresNotes ecritures;
    private final GenerateurIdentifiant identifiants;

    public GenererNoteGestionnaire(Lectures lectures, EcrituresNotes ecritures, GenerateurIdentifiant identifiants) {
        this.lectures = lectures;
        this.ecritures = ecritures;
        this.identifiants = identifiants;
    }

    public Generee traiter(GenererNoteCommande commande) {
        InterventionResumeVue intervention = lectures.interventions().parId(commande.locataire(), commande.intervention())
                .map(lue -> lectures.habillage().detail(commande.locataire(), lue)).orElseThrow(InterventionIntrouvable::new).resume();
        ModeleNote modele = lectures.modeles().parId(commande.locataire(), new ModeleNoteId(uuid(commande.modele())))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("modeleId", MODELE_INCONNU));
        NoteEvolutive note = NoteEvolutive.generer(new NoteEvolutive.Identite(new NoteId(identifiants.nouveau()), commande.locataire(),
                        commande.intervention(), new PatientRef(intervention.patientId()), modele.identite().id(),
                        modele.definition().typeDocument()),
                modele.rendre(donnees(intervention, commande.langue())), commande.auteur(), ecritures.maintenant());
        ecritures.ajouter(note);
        return new Generee(note.identite().id(), note.revision().version().numero());
    }

    private static DonneesRendu donnees(InterventionResumeVue intervention, String langue) {
        Map<VariableNote, String> valeurs = new EnumMap<>(VariableNote.class);
        valeurs.put(VariableNote.TYPE, libelle(intervention.etat().type(), langue));
        valeurs.put(VariableNote.RECOMMANDATION, intervention.etat().recommandation());
        valeurs.put(VariableNote.RESULTAT, intervention.etat().resultat().map(resultat -> libelle(resultat, langue)).orElse(""));
        valeurs.put(VariableNote.DATE, intervention.du().toString());
        return new DonneesRendu(valeurs);
    }

    private static String libelle(ValeurInterventionVue valeur, String langue) {
        return valeur.libelles().getOrDefault(langue, valeur.libelles().getOrDefault("fr-CA", valeur.code()));
    }

    private static UUID uuid(String saisi) {
        if (saisi == null) {
            throw ValidationEchouee.surLeChamp("modeleId", MODELE_INCONNU);
        }
        try {
            return UUID.fromString(saisi);
        } catch (IllegalArgumentException malForme) {
            throw ValidationEchouee.surLeChamp("modeleId", MODELE_INCONNU);
        }
    }
}
