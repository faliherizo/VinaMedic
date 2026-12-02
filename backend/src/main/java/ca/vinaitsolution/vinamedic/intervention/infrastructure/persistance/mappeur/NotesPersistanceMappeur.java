package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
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
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.SignatureNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.VersionNote;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.ModeleNoteJpa;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.NoteJpa;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.SignatureNoteJpa;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.VersionNoteJpa;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

/** Passage entre les agrégats des notes (VM-13) et leurs lignes ; libellés des modèles en JSON. */
@Component
public class NotesPersistanceMappeur {

    private static final TypeReference<Map<String, String>> LIBELLES = new TypeReference<>() {
    };

    private final JsonMapper json;

    public NotesPersistanceMappeur(JsonMapper json) {
        this.json = json;
    }

    public ModeleNoteJpa modele(ModeleNote modele) {
        Revision revision = modele.revision();
        return new ModeleNoteJpa(new ModeleNoteJpa.Ligne(modele.identite().locataire().valeur(), modele.identite().id().valeur(),
                modele.identite().code().valeur(), definition(modele.definition()), revision(revision)));
    }

    public ModeleNoteJpa.Definition definition(ModeleNote.Definition definition) {
        return new ModeleNoteJpa.Definition(json.writeValueAsString(definition.libelles().parLangue()), definition.typeDocument().code(),
                definition.corps().valeur(), definition.estActif());
    }

    public ModeleNote modele(ModeleNoteJpa jpa) {
        ModeleNoteJpa.Ligne ligne = jpa.ligne();
        ModeleNoteJpa.Definition definition = ligne.definition();
        return new ModeleNote(new ModeleNote.Identite(new ModeleNoteId(ligne.id()), new LocataireId(ligne.locataireId()),
                new CodeModele(ligne.code())), new ModeleNote.Definition(new LibellesModele(libelles(definition.libelles())),
                new CodeValeur(definition.typeDocument()), new CorpsModele(definition.corps()), definition.estActif()),
                revision(ligne.revision()));
    }

    public Map<String, String> libelles(String enJson) {
        return json.readValue(enJson, LIBELLES);
    }

    public static NoteJpa note(NoteEvolutive note) {
        NoteEvolutive.Identite identite = note.identite();
        return new NoteJpa(new NoteJpa.Ligne(identite.locataire().valeur(), identite.id().valeur(),
                new NoteJpa.Rattachement(identite.intervention().valeur(), identite.patient().valeur(), identite.modele().valeur(),
                        identite.typeDocument().code()), note.versions().size(), note.versions().getFirst().le(), revision(note.revision())));
    }

    public static VersionNoteJpa version(NoteEvolutive note, VersionNote version) {
        return new VersionNoteJpa(new VersionNoteJpa.Ligne(note.identite().locataire().valeur(), note.identite().id().valeur(),
                version.no(), version.contenu().valeur(), version.par().sujet(), version.le()));
    }

    public static SignatureNoteJpa signature(NoteEvolutive note, SignatureNote signature) {
        Scelle scelle = signature.scelle();
        return new SignatureNoteJpa(new SignatureNoteJpa.Ligne(note.identite().locataire().valeur(), note.identite().id().valeur(),
                signature.version(), signature.signataire().sujet(), signature.le(),
                new SignatureNoteJpa.Scellee(scelle.empreinte(), scelle.sceau(), scelle.algorithme(), scelle.cle())));
    }

    public static NoteEvolutive note(NoteJpa jpa, List<VersionNoteJpa> versions, List<SignatureNoteJpa> signatures) {
        NoteJpa.Ligne ligne = jpa.ligne();
        NoteJpa.Rattachement rattachement = ligne.rattachement();
        return new NoteEvolutive(new NoteEvolutive.Identite(new NoteId(ligne.id()), new LocataireId(ligne.locataireId()),
                new InterventionId(rattachement.interventionId()), new PatientRef(rattachement.patientId()),
                new ModeleNoteId(rattachement.modeleId()), new CodeValeur(rattachement.typeDocument())),
                new NoteEvolutive.Historique(versions.stream().map(NotesPersistanceMappeur::version).toList(),
                        signatures.stream().map(NotesPersistanceMappeur::signature).toList()), revision(ligne.revision()));
    }

    public static VersionNote version(VersionNoteJpa jpa) {
        VersionNoteJpa.Ligne ligne = jpa.ligne();
        return new VersionNote(ligne.no(), new ContenuNote(ligne.contenu()), new Acteur(ligne.par()), ligne.le());
    }

    public static SignatureNote signature(SignatureNoteJpa jpa) {
        SignatureNoteJpa.Ligne ligne = jpa.ligne();
        SignatureNoteJpa.Scellee scellee = ligne.scellee();
        return new SignatureNote(ligne.versionNo(), new Acteur(ligne.signataire()), ligne.le(),
                new Scelle(scellee.empreinte(), scellee.sceau(), scellee.algorithme(), scellee.cle()));
    }

    public static ModeleNoteJpa.Revision revision(Revision revision) {
        return new ModeleNoteJpa.Revision(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElse(null), revision.le());
    }

    public static Revision revision(ModeleNoteJpa.Revision revision) {
        return InterventionPersistanceMappeur.revision(revision.version(), revision.par(), revision.le());
    }
}
