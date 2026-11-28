/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesMicrobiologie = {
  antibiogrammes: (locataire: string, patient: string, page: number) => ["microbiologie", locataire, "antibiogrammes", patient, page] as const,
  /** Préfixe de tous les calculs du tenant : une nouvelle version des paramètres (seuil) les rend tous périmés. */
  cumuls: (locataire: string) => ["microbiologie", locataire, "cumul"] as const,
  /** Un calcul par périmètre : `perimetre` est la sérialisation des filtres (celle de l'URL). */
  cumul: (locataire: string, perimetre: string) => ["microbiologie", locataire, "cumul", perimetre] as const,
  optionsCumul: (locataire: string) => ["microbiologie", locataire, "options-cumul"] as const,
  parametresCumul: (locataire: string) => ["microbiologie", locataire, "parametres-cumul"] as const,
};
