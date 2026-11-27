export type EtatIdentite = "PROVISOIRE" | "CONFIRMEE" | "FUSIONNEE";

export interface PatientResume {
  readonly id: string;
  readonly nom: string;
  readonly prenom: string;
  readonly dateNaissance: string;
  readonly etatIdentite: EtatIdentite;
}

/** Identifiant affiché masqué ; la valeur en clair n'est jamais conservée dans le modèle. */
export interface IdentifiantMasque {
  readonly id: string;
  readonly typeIdentifiantId: string;
  readonly valeurMasquee: string;
}

export interface FichePatient extends PatientResume {
  readonly identifiants: readonly IdentifiantMasque[];
  /** Valeur du catalogue des sexes désigné (ST-13 bis) ; nul : non renseigné. */
  readonly sexeId: string | null;
}

/** Catalogue du tenant proposé à la désignation. */
export interface CataloguePatient {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

/** Valeur du catalogue des sexes désigné. */
export interface SexePatient {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly estEnVigueur: boolean;
}

/** Catalogue des sexes désigné (nul : aucun), catalogues à désigner et valeurs du catalogue désigné (ST-13 bis). */
export interface ParametresPatient {
  readonly catalogueSexesId: string | null;
  readonly catalogues: readonly CataloguePatient[];
  readonly sexes: readonly SexePatient[];
}

export interface PagePatients {
  readonly elements: readonly PatientResume[];
  readonly page: number;
  readonly totalPages: number;
}

/** Libellés d'un type d'identifiant, par langue, tels que configurés par le tenant. */
export interface LibellesType {
  readonly id: string;
  readonly libelles: Readonly<Record<string, string>>;
}

/** Libellé dans la langue demandée, à défaut en français, à défaut absent (type retiré). */
export function libelleType(types: readonly LibellesType[], id: string, langue: string): string | undefined {
  const type = types.find((candidat) => candidat.id === id);
  return type?.libelles[langue] ?? type?.libelles["fr-CA"];
}

export interface CriteresRecherche {
  readonly nom: string;
  readonly dateNaissance: string;
  readonly page: number;
}

/** Identifiant recherché par valeur exacte (EF-025) : transmis dans le corps de la requête, jamais dans l'URL ni dans un cache. */
export interface IdentifiantRecherche {
  readonly codeType: string;
  readonly valeur: string;
}

/** Type d'identifiant actif du tenant, proposé à la recherche par valeur exacte (EF-025). */
export interface TypeRecherchable {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}
