/** Clés de cache, toujours préfixées du tenant. */
export const clesIntegration = {
  connecteurs: (locataire: string) => ["integration", locataire, "connecteurs"] as const,
  toutesExceptions: (locataire: string) => ["integration", locataire, "exceptions"] as const,
  exceptions: (locataire: string, page: number) => ["integration", locataire, "exceptions", page] as const,
  installations: (locataire: string) => ["integration", locataire, "installations"] as const,
  types: (locataire: string) => ["integration", locataire, "types"] as const,
  lots: (locataire: string, page: number) => ["integration", locataire, "lots", page] as const,
  ecouteurs: (locataire: string) => ["integration", locataire, "ecouteurs"] as const,
};
