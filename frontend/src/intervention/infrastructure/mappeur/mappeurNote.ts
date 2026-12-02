import type { EtatNote, ModeleNote, Note, NoteResume, SignatureNote, StatutVerification, VerificationNote } from "../../domaine/modele/Note";
import type { ModeleNoteDto, NoteDto, NoteResumeDto, SignatureNoteDto, VerificationNoteDto } from "../dto/NoteDto";

export function versModele(dto: ModeleNoteDto): ModeleNote {
  return { ...dto, libelles: { ...dto.libelles } };
}

export function versResume(dto: NoteResumeDto): NoteResume {
  return { ...dto, etat: dto.etat as EtatNote };
}

/** Le nom affiché remplace le sujet quand l'annuaire le connaît. */
function versSignature(dto: SignatureNoteDto): SignatureNote {
  return { version: dto.version, signataire: dto.signataireNom ?? dto.signataire, le: dto.le, empreinte: dto.empreinte };
}

export function versNote(dto: NoteDto): Note {
  return { id: dto.id, interventionId: dto.interventionId, typeDocument: dto.typeDocument, etat: dto.etat as EtatNote,
    versions: dto.versions.map((version) => ({ no: version.no, contenu: version.contenu, par: version.parNom ?? version.par, le: version.le })),
    signatures: dto.signatures.map(versSignature), version: dto.version };
}

export function versVerification(dto: VerificationNoteDto): VerificationNote {
  return { statut: dto.statut as StatutVerification, signature: dto.signature === null ? null : versSignature(dto.signature) };
}
