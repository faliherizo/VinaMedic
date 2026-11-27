/** Clés de cache, toujours préfixées du tenant. */
export const clesLaboratoire = {
  parametres: (locataire: string) => ["laboratoire", locataire, "parametres"] as const,
};
