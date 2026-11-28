import type { AntibiogrammeCumule, CaseCumulee, OrganismeCumule } from "../modele/AntibiogrammeCumule";

/** Contenu d'une case : % S rendu, masqué sous le seuil (R-8), ou molécule non testée (aucune case servie). */
export type ContenuCase =
  | { readonly nature: "rendue"; readonly pourcentage: number; readonly testes: number }
  | { readonly nature: "sousSeuil"; readonly testes: number }
  | { readonly nature: "nonTestee" };

export interface LigneCumulee {
  readonly organisme: OrganismeCumule;
  /** Une cellule par antimicrobien, dans l'ordre des colonnes servi par l'API. */
  readonly cellules: readonly { readonly antimicrobien: string; readonly contenu: ContenuCase }[];
}

const DECIMALES_MAXIMALES = 2;
const CENTIEME = 100;

function contenuDe(cas: CaseCumulee | undefined): ContenuCase {
  if (cas === undefined) return { nature: "nonTestee" };
  if (cas.sousSeuil || cas.pourcentageSensible === null) return { nature: "sousSeuil", testes: cas.testes };
  return { nature: "rendue", pourcentage: cas.pourcentageSensible, testes: cas.testes };
}

/**
 * Grille organisme (lignes, ordre de l'API) × antimicrobien (colonnes, ordre de l'API). Une case sans % S est toujours traitée
 * comme masquée : le client ne recalcule jamais un pourcentage que le serveur n'a pas rendu.
 */
export function lignesCumulees(cumul: AntibiogrammeCumule): readonly LigneCumulee[] {
  const parCle = new Map(cumul.cases.map((cas) => [`${cas.organismeId}|${cas.antimicrobien}`, cas]));
  return cumul.organismes.map((organisme) => ({
    organisme,
    cellules: cumul.antimicrobiens.map((antimicrobien) => ({ antimicrobien: antimicrobien.code,
      contenu: contenuDe(parCle.get(`${organisme.id}|${antimicrobien.code}`)) })),
  }));
}

/** Vrai si le périmètre ne compte aucun premier isolat. */
export function estVide(cumul: AntibiogrammeCumule): boolean {
  return cumul.premiersIsolats === 0 || cumul.organismes.length === 0;
}

/** Date ISO (AAAA-MM-JJ, jour local) en toutes lettres dans la langue de l'interface ; telle quelle si elle est illisible. */
export function formaterDate(iso: string, langue: string): string {
  const morceaux = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso);
  if (morceaux === null) return iso;
  const date = new Date(Number(morceaux[1]), Number(morceaux[2]) - 1, Number(morceaux[3]));
  return new Intl.DateTimeFormat(langue, { dateStyle: "long" }).format(date);
}

/** % S dans la langue de l'interface, au plus deux décimales (60 → « 60 % », 66,67 → « 66,67 % » en fr-CA). */
export function formaterPourcentage(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { style: "percent", maximumFractionDigits: DECIMALES_MAXIMALES }).format(valeur / CENTIEME);
}
