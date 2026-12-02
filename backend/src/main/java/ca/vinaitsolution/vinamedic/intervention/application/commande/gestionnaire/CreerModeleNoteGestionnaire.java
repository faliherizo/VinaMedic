package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CreerModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.validator.ModeleNoteValidator;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;

/** Crée un modèle de note (VM-13) : code unique dans le tenant, au plus 200 modèles. */
public class CreerModeleNoteGestionnaire {

    /** Modèle créé et sa version (ETag). */
    public record Cree(ModeleNoteId id, VersionAgregat version) {
    }

    private final ModeleNoteValidator validateur;
    private final ModeleNoteRepository modeles;
    private final GenerateurIdentifiant identifiants;
    private final Horloge horloge;

    public CreerModeleNoteGestionnaire(ModeleNoteValidator validateur, ModeleNoteRepository modeles, GenerateurIdentifiant identifiants,
                                       Horloge horloge) {
        this.validateur = validateur;
        this.modeles = modeles;
        this.identifiants = identifiants;
        this.horloge = horloge;
    }

    public Cree traiter(CreerModeleNoteCommande commande) {
        ModeleNoteValidator.Creation creation = validateur.creation(commande.locataire(), commande.code(), commande.saisie());
        ModeleNote modele = ModeleNote.creer(new ModeleNote.Identite(new ModeleNoteId(identifiants.nouveau()), commande.locataire(),
                creation.code()), creation.definition(), commande.auteur(), horloge.maintenant());
        modeles.ajouter(modele);
        return new Cree(modele.identite().id(), modele.revision().version());
    }
}
