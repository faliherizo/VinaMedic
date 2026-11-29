import type { FiltresInterventions } from "../../domaine/modele/Intervention";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesIntervention = {
  interventions: (locataire: string) => ["intervention", locataire, "interventions"] as const,
  page: (locataire: string, filtres: FiltresInterventions, page: number) =>
    ["intervention", locataire, "interventions", filtres.patientId, filtres.type, filtres.resultat, filtres.enAttente, page] as const,
  detail: (locataire: string, id: string) => ["intervention", locataire, "interventions", "detail", id] as const,
  catalogues: (locataire: string) => ["intervention", locataire, "catalogues"] as const,
  alerte: (locataire: string, id: string | null) => ["intervention", locataire, "alerte", id] as const,
};
