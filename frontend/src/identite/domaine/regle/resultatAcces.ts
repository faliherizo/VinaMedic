/** Résultat écrit d'une entrée du journal des accès (EF-34) : jamais porté par la seule couleur. */
export type ResultatAcces = "REUSSI" | "REFUSE" | "INFORMATION";

const REUSSIS: ReadonlySet<string> = new Set(["CONNEXION_REUSSIE", "SECOND_FACTEUR_REUSSI"]);
const REFUSES: ReadonlySet<string> = new Set(["CONNEXION_REFUSEE", "SECOND_FACTEUR_REFUSE", "REAUTHENTIFICATION_REFUSEE"]);

export function resultatAcces(nature: string): ResultatAcces {
  if (REUSSIS.has(nature)) return "REUSSI";
  if (REFUSES.has(nature)) return "REFUSE";
  return "INFORMATION";
}
