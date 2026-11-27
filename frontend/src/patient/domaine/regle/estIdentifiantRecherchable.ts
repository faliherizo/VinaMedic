import type { IdentifiantRecherche } from "../modele/Patient";

/** Un type choisi et une valeur non vide (EF-025) ; la validation selon l'algorithme du type reste au serveur. */
export function estIdentifiantRecherchable(identifiant: IdentifiantRecherche): boolean {
  return identifiant.codeType.length > 0 && identifiant.valeur.trim().length > 0;
}
