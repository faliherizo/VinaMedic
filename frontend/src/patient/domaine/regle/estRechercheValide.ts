import type { CriteresRecherche } from "../modele/Patient";

export const LONGUEUR_MINIMALE_NOM = 2;

/** Même règle que le serveur : un nom saisi compte au moins deux caractères ; un critère au moins. */
export function estRechercheValide(criteres: CriteresRecherche): boolean {
  const nom = criteres.nom.trim();
  if (nom.length > 0) return nom.length >= LONGUEUR_MINIMALE_NOM;
  return criteres.dateNaissance.length > 0;
}
