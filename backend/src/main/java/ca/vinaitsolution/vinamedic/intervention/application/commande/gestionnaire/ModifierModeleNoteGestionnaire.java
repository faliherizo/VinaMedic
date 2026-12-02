package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ModifierModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.validator.ModeleNoteValidator;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.ModeleNoteIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ModeleNoteRepository;

/** Modifie un modèle de note sur la version lue (ADR 0040) ; le code ne change pas. */
public class ModifierModeleNoteGestionnaire {

    private final ModeleNoteValidator validateur;
    private final ModeleNoteRepository modeles;
    private final Horloge horloge;

    public ModifierModeleNoteGestionnaire(ModeleNoteValidator validateur, ModeleNoteRepository modeles, Horloge horloge) {
        this.validateur = validateur;
        this.modeles = modeles;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(ModifierModeleNoteCommande commande) {
        ModeleNote modele = modeles.parId(commande.locataire(), commande.id()).orElseThrow(ModeleNoteIntrouvable::new);
        ModeleNote.Definition definition = validateur.definition(commande.locataire(), commande.saisie());
        modele.modifier(definition, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        modeles.enregistrer(modele);
        return modele.revision().version();
    }
}
