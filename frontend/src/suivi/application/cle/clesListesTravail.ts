import type { CriteresListe } from "../../domaine/modele/ListesTravail";

/** Clés de cache des listes de travail, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesListesTravail = {
  tout: (locataire: string) => ["listes-travail", locataire] as const,
  listes: (locataire: string, page: number) => ["listes-travail", locataire, "listes", page] as const,
  liste: (locataire: string, id: string) => ["listes-travail", locataire, "liste", id] as const,
  options:(locataire: string) => ["listes-travail", locataire, "options"] as const,
  usagers: (locataire: string, liste: string, criteres: CriteresListe, page: number) =>
    ["listes-travail", locataire, "usagers", liste, criteres, page] as const,
  valeursFiltres: (locataire: string, liste: string) => ["listes-travail", locataire, "usagers", liste, "valeurs-filtres"] as const,
  suivi: (locataire: string, patient: string) => ["listes-travail", locataire, "suivi", patient] as const,
  destinataires: (locataire: string, page: number) => ["listes-travail", locataire, "destinataires", page] as const,
};
