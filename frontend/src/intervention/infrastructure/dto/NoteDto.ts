/** Contrat d'API des notes (VM-13), tel que l'OpenAPI le décrit. */
export interface ModeleNoteDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Record<string, string>;
  readonly typeDocument: string;
  readonly corps: string;
  readonly estActif: boolean;
  readonly version: number;
}

export interface NoteResumeDto {
  readonly id: string;
  readonly modeleId: string;
  readonly typeDocument: string;
  readonly etat: string;
  readonly versionCourante: number;
  readonly modifieeLe: string;
  readonly version: number;
}

export interface SignatureNoteDto {
  readonly version: number;
  readonly signataire: string;
  readonly signataireNom: string | null;
  readonly le: string;
  readonly empreinte: string;
}

export interface NoteDto {
  readonly id: string;
  readonly interventionId: string;
  readonly typeDocument: string;
  readonly etat: string;
  readonly versions: readonly { readonly no: number; readonly contenu: string; readonly par: string; readonly parNom: string | null;
    readonly le: string }[];
  readonly signatures: readonly SignatureNoteDto[];
  readonly version: number;
}

export interface VerificationNoteDto {
  readonly statut: string;
  readonly signature: SignatureNoteDto | null;
}

export interface ParametresNotesDto {
  readonly typeAssuranceMaladie: string | null;
  readonly strategieDepot?: string;
  readonly destinationDepot?: { readonly hote: string; readonly port: number; readonly estTls: boolean } | null;
  readonly strategieSignature?: string;
  readonly certificatEtablissement?: {
    readonly sujet: string;
    readonly emetteur: string;
    readonly valideDu: string;
    readonly valideAu: string;
    readonly empreinte: string;
  } | null;
  readonly vinaSign?: { readonly serveur: string; readonly clientId: string } | null;
}

export interface DepotDto {
  readonly id: string;
  readonly noteId: string;
  readonly version: number;
  readonly versionRemplacee: number | null;
  readonly strategie: string;
  readonly statut: string;
  readonly tentatives: number;
  readonly motif: string | null;
  readonly creeLe: string;
  readonly traiteLe: string | null;
}

export interface PageDepotsDto {
  readonly elements: readonly DepotDto[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}
