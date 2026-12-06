/** Liste traduite (étapes, notions d'une aide) : ses textes, ou aucun si la ressource n'est pas une liste. */
export function textesDeListe(valeur: unknown): readonly string[] {
  return Array.isArray(valeur) ? valeur.filter((element): element is string => typeof element === "string") : [];
}
