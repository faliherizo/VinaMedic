/** Manière de lire l'ADT pour composer les membres d'une liste (type fermé du code, VM-09) ; l'unité et la spécialité sont des données. */
export type NaturePortee = "UNITE" | "SPECIALITE" | "PERSONNELLE";

/** Champs de tri sur liste blanche (EF-17) ; `PRIORITE` par défaut. */
export type ChampTriListe = "PRIORITE" | "AGE" | "SEXE" | "SPECIALITE" | "MOTIF" | "DUREE";

export type OrdreTri = "asc" | "desc";

export interface PageDe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Liste de travail du tenant : nom et portée ; `version` sert à l'édition concurrente (ADR 0040). */
export interface ListeTravail {
  readonly id: string;
  readonly nom: string;
  readonly nature: NaturePortee;
  readonly uniteId: string | null;
  readonly specialiteCode: string | null;
  readonly version: number;
}

export interface NouvelleListe {
  readonly nom: string;
  readonly nature: NaturePortee;
  readonly uniteId: string;
  readonly specialiteCode: string;
}

export interface UniteProposee {
  readonly id: string;
  readonly nom: string;
  readonly installationId: string;
  readonly installationNom: string;
}

export interface CodeTraduit {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface OptionsListes {
  readonly unites: readonly UniteProposee[];
  readonly specialites: readonly CodeTraduit[];
}

/**
 * Tri et filtres des usagers d'une liste, communs à la page et à l'export (EF-17, VM-19, VM-26) : filtres en ET, valeurs d'un même
 * filtre en OU ; un filtre vide ne restreint rien. Médecins, motifs d'admission (PV2-3) et spécialités sont des codes reçus de l'ADT.
 */
export interface CriteresListe {
  readonly tri: ChampTriListe;
  readonly ordre: OrdreTri;
  readonly enAlerte: boolean;
  readonly medecins: readonly string[];
  readonly motifs: readonly string[];
  readonly specialites: readonly string[];
}

/** Valeurs proposées aux filtres : celles que portent les usagers de la liste, triées par code. */
export interface ValeursFiltresListe {
  readonly medecins: readonly { readonly code: string; readonly nom: string }[];
  readonly motifs: readonly CodeTraduit[];
  readonly specialites: readonly CodeTraduit[];
}

export interface EntreeUsager {
  readonly version: number;
  readonly annotation: string | null;
  readonly modifieeLe: string;
}

export interface SejourUsager {
  readonly id: string;
  readonly installationId: string;
  readonly uniteId: string | null;
  readonly dansLUniteDepuis: string | null;
  readonly admisLe: string;
  readonly sortiLe: string | null;
  readonly dureeJours: number;
  readonly specialite: CodeTraduit | null;
  readonly medecin: { readonly code: string; readonly nom: string } | null;
  readonly motif: CodeTraduit | null;
  readonly sexe: string | null;
  readonly age: number | null;
}

export interface AlertesUsager {
  readonly ouvertes: number;
  readonly nouvellesDuJour: number;
  readonly prioriteCode: string | null;
  readonly prioriteRang: number | null;
}

/** Membre composé d'une liste (EF-09, EF-17) : sa présence vient de la portée ou d'un ajout ; aucune identité nominative. */
export interface UsagerListe {
  readonly patientId: string;
  readonly origine: "PORTEE" | "AJOUTE";
  readonly entree: EntreeUsager | null;
  readonly sejour: SejourUsager | null;
  readonly alertes: AlertesUsager;
  readonly suivi: { readonly responsable: string; readonly depuis: string } | null;
}

/** Entrée enregistrée (ajout, retrait, annotation). */
export interface EntreeListe {
  readonly patientId: string;
  readonly estRetire: boolean;
  readonly annotation: string | null;
  readonly version: number;
}

/** Suivi d'un usager : responsable (nom affiché seulement), depuis quand ; `version` absente tant que personne ne le suit. */
export interface SuiviUsager {
  readonly estSuivi: boolean;
  readonly responsable: string | null;
  readonly estMoi: boolean;
  readonly depuis: string | null;
  readonly version: number | null;
}

export interface Destinataire {
  readonly id: string;
  readonly nom: string;
}
