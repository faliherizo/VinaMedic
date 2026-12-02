package ca.vinaitsolution.vinamedic.intervention.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CreerModeleNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.TypesDocuments;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.ModeleNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.TypesDocumentsNonDesignes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CorpsModele;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.LibellesModele;

import java.util.Optional;

/** Saisie d'un modèle de note : chaque champ invalide est nommé, toutes les erreurs en une fois (400). */
public class ModeleNoteValidator {

    public static final String TYPE_DOCUMENT_INCONNU = "intervention.modele.type-document-inconnu";

    private final TypesDocuments typesDocuments;

    public ModeleNoteValidator(TypesDocuments typesDocuments) {
        this.typesDocuments = typesDocuments;
    }

    /** Code et définition d'un modèle à créer. */
    public record Creation(CodeModele code, ModeleNote.Definition definition) {
    }

    /** Création validée : les erreurs du code et de la définition sont rendues ensemble. */
    public Creation creation(LocataireId locataire, String code, CreerModeleNoteCommande.SaisieModele saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeModele> valide = erreurs.champ(() -> new CodeModele(code));
        ModeleNote.Definition definition = definition(locataire, saisie, erreurs);
        return new Creation(valide.orElseThrow(), definition);
    }

    public ModeleNote.Definition definition(LocataireId locataire, CreerModeleNoteCommande.SaisieModele saisie) {
        return definition(locataire, saisie, new ErreursValidation());
    }

    private ModeleNote.Definition definition(LocataireId locataire, CreerModeleNoteCommande.SaisieModele saisie,
                                             ErreursValidation erreurs) {
        if (!typesDocuments.estDesigne(locataire)) {
            throw new TypesDocumentsNonDesignes();
        }
        Optional<LibellesModele> libelles = erreurs.champ(() -> new LibellesModele(saisie.libelles()));
        Optional<CorpsModele> corps = erreurs.champ(() -> new CorpsModele(saisie.corps()));
        boolean estConnu = typesDocuments.valeurs(locataire).stream().filter(ValeurInterventionVue::estEnVigueur)
                .anyMatch(valeur -> valeur.code().equals(saisie.typeDocument()));
        if (!estConnu) {
            erreurs.ajouter("typeDocument", TYPE_DOCUMENT_INCONNU);
        }
        erreurs.verifier();
        return new ModeleNote.Definition(libelles.orElseThrow(), new CodeValeur(saisie.typeDocument()), corps.orElseThrow(),
                saisie.estActif());
    }
}
