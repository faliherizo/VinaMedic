package ca.vinaitsolution.vinamedic.intervention.api.mappeur;

import ca.vinaitsolution.vinamedic.intervention.api.dto.ModeleNoteReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.NoteReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.NoteResumeReponse;
import ca.vinaitsolution.vinamedic.intervention.api.dto.VerificationNoteReponse;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ModeleNoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.VerificationNoteVue;

/** Vues des notes vers leurs réponses d'API. */
public final class NotesMappeur {

    private NotesMappeur() {
    }

    public static ModeleNoteReponse modele(ModeleNoteVue vue) {
        return new ModeleNoteReponse(vue.id(), vue.code(), vue.libelles(), vue.typeDocument(), vue.corps(), vue.estActif(), vue.version());
    }

    public static NoteResumeReponse resume(NoteResumeVue vue) {
        return new NoteResumeReponse(vue.id(), vue.modeleId(), vue.typeDocument(), vue.etat(), vue.versionCourante(), vue.modifieeLe(),
                vue.version());
    }

    public static NoteReponse note(NoteVue vue) {
        return new NoteReponse(vue.id(), vue.interventionId(), vue.patientId(), vue.modeleId(), vue.typeDocument(), vue.etat(),
                vue.versions().stream().map(version -> new NoteReponse.VersionNoteReponse(version.no(), version.contenu(),
                        version.par().sujet(), version.par().nomAffiche().orElse(null), version.le())).toList(),
                vue.signatures().stream().map(NotesMappeur::signature).toList(), vue.version());
    }

    public static VerificationNoteReponse verification(VerificationNoteVue vue) {
        return new VerificationNoteReponse(vue.statut(), vue.signature().map(NotesMappeur::signature).orElse(null));
    }

    private static NoteReponse.SignatureNoteReponse signature(NoteVue.SignatureVue signature) {
        return new NoteReponse.SignatureNoteReponse(signature.version(), signature.signataire().sujet(),
                signature.signataire().nomAffiche().orElse(null), signature.le(), signature.empreinte(), signature.algorithme(),
                signature.cle());
    }
}
