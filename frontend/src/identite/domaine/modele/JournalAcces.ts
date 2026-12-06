/** Natures du journal des accès (ADR 0045), liste fermée du serveur. */
export const NATURES_ACCES = [
  "CONNEXION_REUSSIE", "CONNEXION_REFUSEE", "SECOND_FACTEUR_EXIGE", "SECOND_FACTEUR_REUSSI", "SECOND_FACTEUR_REFUSE",
  "SECOND_FACTEUR_ENROLE", "SECOND_FACTEUR_REINITIALISE", "ROLES_RETIRES_PAR_ANNUAIRE", "DECONNEXION", "REAUTHENTIFICATION_REFUSEE",
] as const;

export type NatureAcces = (typeof NATURES_ACCES)[number];

/** Maillon de la chaîne d'empreintes (VM-21) ; absent pour une entrée antérieure à la chaîne. */
export interface ChainageAcces {
  readonly rang: number;
  readonly precedente: string;
  readonly empreinte: string;
}

/** Entrée du journal des accès (EF-34) : jamais de mot de passe, de code ni de jeton. */
export interface EntreeJournalAcces {
  readonly horodatage: string;
  readonly nature: string;
  readonly sujet: string;
  readonly methode: string;
  readonly origine: string;
  readonly detail: string;
  readonly chainage: ChainageAcces | null;
}

/** Filtres portés par l'URL : natures (OU entre elles), sujet exact, période de jours inclusifs ; vide = non filtré. */
export interface CriteresJournalAcces {
  readonly natures: readonly NatureAcces[];
  readonly sujet: string;
  readonly debut: string;
  readonly fin: string;
}

export interface VerificationJournalAcces {
  readonly estIntegre: boolean;
  readonly maillons: number;
  readonly premierRangAltere: number | null;
}

export interface PageJournalAcces {
  readonly elements: readonly EntreeJournalAcces[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}
