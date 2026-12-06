import type { FiltresInterventions } from "../../domaine/modele/Intervention";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesIntervention = {
  interventions: (locataire: string) => ["intervention", locataire, "interventions"] as const,
  page: (locataire: string, filtres: FiltresInterventions, page: number) => ["intervention", locataire, "interventions", filtres, page] as const,
  unitesFiltre: (locataire: string) => ["intervention", locataire, "unites-filtre"] as const,
  detail: (locataire: string, id: string) => ["intervention", locataire, "interventions", "detail", id] as const,
  catalogues: (locataire: string) => ["intervention", locataire, "catalogues"] as const,
  alerte: (locataire: string, id: string | null) => ["intervention", locataire, "alerte", id] as const,
  /**
   * Préfixe des alertes du tenant tenues en cache par le module decision (convention de clé partagée, sans importer ce module) :
   * une consignation en réponse à une alerte la fait passer à « traitée », la liste des alertes doit être relue.
   */
  alertesDuTenant: (locataire: string) => ["decision", locataire, "alertes"] as const,
};
