import type { TableauRapport } from "../modele/Rapport";

/** Au-delà, le graphique montre les plus grandes valeurs ; le tableau, lui, garde toutes les lignes. */
export const BARRES_MAXIMALES = 15;

export interface Barre {
  readonly libelle: string;
  readonly valeur: number;
}

export interface Graphique {
  /** Code de la colonne mesurée : la première colonne numérique. */
  readonly mesure: string;
  readonly barres: readonly Barre[];
  readonly maximum: number;
}

/**
 * Barres du rapport (EF-07) : la première mesure, libellée par les colonnes texte de la ligne ; les plus grandes d'abord, au plus 15.
 * Aucun graphique sans mesure ni valeur calculable.
 */
export function graphiqueDu(tableau: TableauRapport): Graphique | null {
  const mesure = tableau.colonnes.findIndex((colonne) => colonne.nature === "NOMBRE");
  const colonneMesuree = tableau.colonnes[mesure];
  if (colonneMesuree === undefined) return null;
  const textes = tableau.colonnes.flatMap((colonne, rang) => (colonne.nature === "TEXTE" ? [rang] : []));
  const barres = tableau.lignes.filter((ligne) => ligne[mesure] !== "")
    .map((ligne) => ({ libelle: textes.map((rang) => ligne[rang]).join(" — "), valeur: Number(ligne[mesure]) }))
    .sort((une, autre) => autre.valeur - une.valeur).slice(0, BARRES_MAXIMALES);
  if (barres.length === 0) return null;
  return { mesure: colonneMesuree.code, barres, maximum: Math.max(...barres.map((barre) => barre.valeur), 0) };
}

/** Longueur relative d'une barre, en pourcentage de la plus grande (0 si toutes nulles). */
export function proportion(valeur: number, maximum: number): number {
  return maximum <= 0 ? 0 : Math.max(0, (valeur / maximum) * 100);
}
