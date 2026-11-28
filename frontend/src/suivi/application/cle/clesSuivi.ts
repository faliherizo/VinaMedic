import type { Fenetre } from "../../domaine/modele/LigneTemps";

/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesSuivi = {
  ligneTemps: (locataire: string, patient: string, fenetre: Fenetre | null) =>
    ["suivi", locataire, "ligne-temps", patient, fenetre?.du ?? "", fenetre?.au ?? ""] as const,
};
