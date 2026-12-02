package ca.vinaitsolution.vinamedic.intervention.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.AuteurVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Nomme les auteurs et signataires d'une note lue (annuaire du tenant) ; chaque sujet n'est résolu qu'une fois. */
public final class HabillageNotes {

    private final AnnuaireAuteurs annuaire;

    public HabillageNotes(AnnuaireAuteurs annuaire) {
        this.annuaire = annuaire;
    }

    public NoteVue detail(LocataireId locataire, NoteVue lue) {
        Map<String, Optional<String>> noms = new HashMap<>();
        return new NoteVue(lue.id(), lue.interventionId(), lue.patientId(), lue.modeleId(), lue.typeDocument(), lue.etat(),
                lue.versions().stream().map(version -> new NoteVue.VersionVue(version.no(), version.contenu(),
                        nommer(locataire, version.par(), noms), version.le())).toList(),
                lue.signatures().stream().map(signature -> signature(locataire, signature, noms)).toList(), lue.version());
    }

    public NoteVue.SignatureVue signature(LocataireId locataire, NoteVue.SignatureVue lue) {
        return signature(locataire, lue, new HashMap<>());
    }

    private NoteVue.SignatureVue signature(LocataireId locataire, NoteVue.SignatureVue lue, Map<String, Optional<String>> noms) {
        return new NoteVue.SignatureVue(lue.version(), nommer(locataire, lue.signataire(), noms), lue.le(), lue.empreinte(),
                lue.algorithme(), lue.cle());
    }

    /** Signature du domaine en vue, signataire encore à nommer. */
    public static NoteVue.SignatureVue vue(SignatureNote signature) {
        return new NoteVue.SignatureVue(signature.version(), AuteurVue.lu(signature.signataire().sujet()), signature.le(),
                signature.scelle().empreinte(), signature.scelle().algorithme(), signature.scelle().cle());
    }

    private AuteurVue nommer(LocataireId locataire, AuteurVue auteur, Map<String, Optional<String>> noms) {
        return auteur.nomme(noms.computeIfAbsent(auteur.sujet(), sujet -> annuaire.nomAffiche(locataire, new Acteur(sujet))));
    }
}
