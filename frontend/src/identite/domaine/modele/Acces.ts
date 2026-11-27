/** Rôle du tenant : un ensemble nommé de permissions définies par le logiciel (MT-07). */
export interface Role {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly permissions: readonly string[];
}

/** Utilisateur inscrit par le tenant, identifié par son sujet chez le fournisseur d'identité. */
export interface Utilisateur {
  readonly id: string;
  readonly sujet: string;
  readonly nomAffiche: string;
  readonly estActif: boolean;
}

/** Attribution d'un rôle ; `installationId` nul = tout le tenant. */
export interface Attribution {
  readonly id: string;
  readonly roleId: string;
  readonly codeRole: string;
  readonly installationId: string | null;
}

/** Installation proposée comme portée d'une attribution. */
export interface InstallationPortee {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface PageUtilisateurs {
  readonly elements: readonly Utilisateur[];
  readonly page: number;
  readonly totalPages: number;
}

export interface NouveauRole {
  readonly code: string;
  readonly nom: string;
  readonly permissions: readonly string[];
}

export interface NouvelUtilisateur {
  readonly sujet: string;
  readonly nomAffiche: string;
}

/** `installationId` vide : tout le tenant. */
export interface NouvelleAttribution {
  readonly roleId: string;
  readonly installationId: string;
}

/** Identité du fournisseur de l'organisation rattachée à un compte (MT-12 a, ADR 0036). */
export interface IdentiteExterne {
  readonly id: string;
  readonly emetteur: string;
  readonly sujetExterne: string;
}

/** Invitation émise : son code n'est montré qu'une fois, à l'administrateur qui le transmet. */
export interface Invitation {
  readonly code: string;
  readonly expireLe: string;
}
