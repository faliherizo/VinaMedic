import { STRATEGIES_DEPOT, type Depot, type ParametresDepot } from "../../domaine/modele/Depot";
import type { EtatNote, ModeleNote, Note, NoteResume, SignatureNote, StatutVerification, VerificationNote } from "../../domaine/modele/Note";
import type { DepotDto, ModeleNoteDto, NoteDto, NoteResumeDto, ParametresNotesDto, SignatureNoteDto, VerificationNoteDto } from "../dto/NoteDto";
import { STRATEGIES_SIGNATURE, type ParametresSignature } from "../../domaine/modele/Signature";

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

export function versDepot(dto: DepotDto): Depot {
  return { ...dto };
}

/** Stratégie lue ; un serveur antérieur à VM-13c (sans stratégie) vaut « aucun dépôt ». */
/** Stratégie de signature (VM-13d) : inconnue ou absente, la plateforme scelle. */
export function versParametresSignature(dto: ParametresNotesDto): ParametresSignature {
  const strategie = STRATEGIES_SIGNATURE.find((candidate) => candidate === dto.strategieSignature) ?? "PLATEFORME";
  return { strategie, certificat: dto.certificatEtablissement ?? null, vinaSign: dto.vinaSign ?? null };
}

export function versParametresDepot(dto: ParametresNotesDto): ParametresDepot {
  const strategie = STRATEGIES_DEPOT.find((candidate) => candidate === dto.strategieDepot) ?? "AUCUN";
  return { strategie, destination: dto.destinationDepot ?? null };
}
