/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesMicrobiologie = {
  antibiogrammes: (locataire: string, patient: string, page: number) => ["microbiologie", locataire, "antibiogrammes", patient, page] as const,
};
