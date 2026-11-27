/**
 * Quantité saisie en nombre : la virgule décimale (fr-CA) vaut le point ; une saisie vide ou non numérique est absente (`null`),
 * et le serveur répond alors « quantité invalide » sur le champ.
 */
export function lireQuantite(saisie: string): number | null {
  const texte = saisie.trim().replace(",", ".");
  if (texte === "") return null;
  const quantite = Number(texte);
  return Number.isFinite(quantite) ? quantite : null;
}
