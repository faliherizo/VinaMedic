package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.intervention.application.port.NoteLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.AuteurVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.NoteVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VersionNote;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.NoteJpa;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur.NotesPersistanceMappeur;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Notes lues en vues (CQRS, ADR 0003) : résumés d'une intervention (au plus 20) ou note détaillée. */
@Repository
public class NoteLectureAdaptateur implements NoteLecture {

    private final NoteRepositoryAdaptateur.Depots depots;
    private final PorteeLocataire portee;

    public NoteLectureAdaptateur(NoteRepositoryAdaptateur.Depots depots, PorteeLocataire portee) {
        this.depots = depots;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoteResumeVue> parIntervention(LocataireId locataire, InterventionId intervention) {
        portee.appliquer(locataire);
        return depots.notes().findByLocataireIdAndInterventionIdOrderByCreeLeDescIdAsc(locataire.valeur(), intervention.valeur(),
                Limit.of(NoteEvolutive.NOTES_PAR_INTERVENTION)).stream().map(note -> resume(locataire, note)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NoteVue> parId(LocataireId locataire, NoteId id) {
        portee.appliquer(locataire);
        return depots.notes().findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(note -> detail(locataire, note));
    }

    private NoteEvolutive agregat(LocataireId locataire, NoteJpa note) {
        return NotesPersistanceMappeur.note(note, depots.versions().findByLocataireIdAndNoteIdOrderByNoAsc(locataire.valeur(),
                note.ligne().id()), depots.signatures().findByLocataireIdAndNoteIdOrderByVersionNoAsc(locataire.valeur(), note.ligne().id()));
    }

    private NoteResumeVue resume(LocataireId locataire, NoteJpa jpa) {
        NoteEvolutive note = agregat(locataire, jpa);
        NoteJpa.Ligne ligne = jpa.ligne();
        return new NoteResumeVue(ligne.id(), ligne.rattachement().modeleId(), ligne.rattachement().typeDocument(), note.etat().name(),
                note.courante().no(), note.courante().le(), ligne.revision().version());
    }

    private NoteVue detail(LocataireId locataire, NoteJpa jpa) {
        NoteEvolutive note = agregat(locataire, jpa);
        NoteJpa.Ligne ligne = jpa.ligne();
        return new NoteVue(ligne.id(), ligne.rattachement().interventionId(), ligne.rattachement().patientId(),
                ligne.rattachement().modeleId(), ligne.rattachement().typeDocument(), note.etat().name(),
                note.versions().stream().map(NoteLectureAdaptateur::version).toList(),
                note.signatures().stream().map(NoteLectureAdaptateur::signature).toList(), ligne.revision().version());
    }

    private static NoteVue.VersionVue version(VersionNote version) {
        return new NoteVue.VersionVue(version.no(), version.contenu().valeur(), AuteurVue.lu(version.par().sujet()), version.le());
    }

    private static NoteVue.SignatureVue signature(SignatureNote signature) {
        return new NoteVue.SignatureVue(signature.version(), AuteurVue.lu(signature.signataire().sujet()), signature.le(),
                signature.scelle().empreinte(), signature.scelle().algorithme(), signature.scelle().cle());
    }
}
