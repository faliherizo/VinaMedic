import type { FiltresAlertes } from "../../domaine/modele/Decision";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesDecision = {
  alertes: (locataire: string) => ["decision", locataire, "alertes"] as const,
  pageAlertes: (locataire: string, filtres: FiltresAlertes, page: number) =>
    ["decision", locataire, "alertes", filtres.etat, filtres.priorite, filtres.nouvellesDuJour, page] as const,
  priorites: (locataire: string) => ["decision", locataire, "priorites"] as const,
  strategies: (locataire: string) => ["decision", locataire, "strategies"] as const,
  regles: (locataire: string) => ["decision", locataire, "regles"] as const,
};
