/** Clés de cache, toujours préfixées du tenant : aucune donnée d'un tenant n'est servie à un autre. */
export const clesPharmacie = {
  antimicrobiens: (locataire: string) => ["pharmacie", locataire, "antimicrobiens"] as const,
  antimicrobien: (locataire: string, id: string) => ["pharmacie", locataire, "antimicrobien", id] as const,
  parametres: (locataire: string) => ["pharmacie", locataire, "parametres"] as const,
};
