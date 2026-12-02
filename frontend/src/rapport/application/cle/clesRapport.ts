import type { CriteresRapport } from "../../domaine/modele/Rapport";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesRapport = {
  tout: (locataire: string) => ["rapport", locataire] as const,
  types: (locataire: string) => ["rapport", locataire, "types"] as const,
  valeursFiltre: (locataire: string, filtre: string) => ["rapport", locataire, "filtres", filtre] as const,
  modeles: (locataire: string) => ["rapport", locataire, "modeles"] as const,
  execution: (locataire: string, criteres: CriteresRapport) => ["rapport", locataire, "execution", criteres] as const,
  executionModele: (locataire: string, id: string) => ["rapport", locataire, "modeles", id, "execution"] as const,
};
