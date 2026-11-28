import type { FenetreInfection } from "../../domaine/modele/AntibiotiquesInfection";
import type { FiltresConsommation } from "../../domaine/modele/Consommation";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesConsommation = {
  indicateurs: (locataire: string, filtres: FiltresConsommation) => ["consommation", locataire, "indicateurs", filtres] as const,
  dimensions: (locataire: string) => ["consommation", locataire, "dimensions"] as const,
  antibiotiquesInfection: (locataire: string, patient: string, fenetre: FenetreInfection) =>
    ["consommation", locataire, "antibiotiques-infection", patient, fenetre] as const,
};
