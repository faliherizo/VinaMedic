/** Clés de cache des notes, toujours préfixées du tenant (une donnée d'un tenant n'est jamais servie à un autre). */
export const clesNotes = {
  tout: (locataire: string) => ["intervention", locataire, "notes"] as const,
  modeles: (locataire: string) => ["intervention", locataire, "notes", "modeles"] as const,
  typesDocuments: (locataire: string) => ["intervention", locataire, "notes", "types-documents"] as const,
  parametresDepot: (locataire: string) => ["intervention", locataire, "notes", "depots", "parametres"] as const,
  depots: (locataire: string, page: number, statut: string | null) => ["intervention", locataire, "notes", "depots", page, statut] as const,
  depotsNote: (locataire: string, id: string) => ["intervention", locataire, "notes", "depots", "note", id] as const,
  parametresSignature: (locataire: string) => ["intervention", locataire, "notes", "parametres", "signature"] as const,
  parametres: (locataire: string) => ["intervention", locataire, "notes", "parametres"] as const,
  parIntervention: (locataire: string, intervention: string) => ["intervention", locataire, "notes", "intervention", intervention] as const,
  note: (locataire: string, id: string) => ["intervention", locataire, "notes", "note", id] as const,
  verification: (locataire: string, id: string) => ["intervention", locataire, "notes", "verification", id] as const,
};
