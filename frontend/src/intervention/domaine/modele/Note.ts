/** Modèle de note du tenant (VM-13, EF-14) : corps préétabli à variables `{{type}}`, `{{recommandation}}`, `{{resultat}}`, `{{date}}`. */
export interface ModeleNote {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly typeDocument: string;
  readonly corps: string;
  readonly estActif: boolean;
  readonly version: number;
}

/** Saisie d'un modèle : le code n'est saisi qu'à la création. */
export interface SaisieModeleNote {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly typeDocument: string;
  readonly corps: string;
  readonly estActif: boolean;
}

export type EtatNote = "BROUILLON" | "SIGNEE";

/** Note d'une intervention, en résumé. */
export interface NoteResume {
  readonly id: string;
  readonly modeleId: string;
  readonly typeDocument: string;
  readonly etat: EtatNote;
  readonly versionCourante: number;
  readonly modifieeLe: string;
  readonly version: number;
}

export interface VersionNote {
  readonly no: number;
  readonly contenu: string;
  readonly par: string;
  readonly le: string;
}

export interface SignatureNote {
  readonly version: number;
  readonly signataire: string;
  readonly le: string;
  readonly empreinte: string;
}

/** Note détaillée : versions en ajout seul, signatures attachées chacune à sa version (EF-15). */
export interface Note {
  readonly id: string;
  readonly interventionId: string;
  readonly typeDocument: string;
  readonly etat: EtatNote;
  readonly versions: readonly VersionNote[];
  readonly signatures: readonly SignatureNote[];
  readonly version: number;
}

export type StatutVerification = "INTACTE" | "ALTEREE" | "NON_SIGNEE";

/** Vérification de la dernière signature : la signature vérifiée nomme le signataire et l'heure. */
export interface VerificationNote {
  readonly statut: StatutVerification;
  readonly signature: SignatureNote | null;
}

/** Type d'identifiant du tenant, désignable comme NAM imprimé sur les notes (EF-16). */
export interface TypeIdentifiantNote {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}
