import type { Antibiotique, Culture, Fenetre, JourAdministre, LigneTemps, Mesure, SejourLigneTemps, StatutResultat } from "../modele/LigneTemps";

const MILLISECONDES_PAR_JOUR = 86_400_000;

function versJour(date: Date): string {
  return date.toISOString().slice(0, 10);
}

function decaler(jour: string, jours: number): string {
  return versJour(new Date(Date.parse(`${jour}T00:00:00Z`) + jours * MILLISECONDES_PAR_JOUR));
}

/** Jours civils de la fenêtre, du premier au dernier (l'axe commun aux quatre familles). */
export function joursDe(fenetre: Fenetre): readonly string[] {
  const nombre = Math.round((Date.parse(`${fenetre.au}T00:00:00Z`) - Date.parse(`${fenetre.du}T00:00:00Z`)) / MILLISECONDES_PAR_JOUR) + 1;
  return Array.from({ length: Math.max(nombre, 0) }, (_, rang) => decaler(fenetre.du, rang));
}

/** Fenêtre de même longueur juste avant (−1) ou juste après (+1). */
export function fenetreVoisine(fenetre: Fenetre, sens: -1 | 1): Fenetre {
  const longueur = joursDe(fenetre).length;
  return { du: decaler(fenetre.du, sens * longueur), au: decaler(fenetre.au, sens * longueur) };
}

/** La ligne du temps ne montre-t-elle rien sur sa fenêtre ? */
export function estVide(ligne: LigneTemps): boolean {
  return ligne.sejours.length + ligne.antibiotiques.length + ligne.cultures.length + ligne.analyses.length === 0;
}

/** Un jour de l'axe pour un séjour : admission, sortie, présence, ou rien. */
export type JourSejour = "ADMISSION" | "SORTIE" | "PRESENT" | null;

export function jourDuSejour(sejour: SejourLigneTemps, jour: string): JourSejour {
  if (jour === sejour.jourAdmission) return "ADMISSION";
  if (jour === sejour.jourSortie) return "SORTIE";
  const estPresent = jour > sejour.jourAdmission && (sejour.jourSortie === null || jour < sejour.jourSortie);
  return estPresent ? "PRESENT" : null;
}

/** Doses d'un antibiotique ce jour-là : vide hors de sa période, liste vide un jour de la période sans dose (écart toléré). */
export function dosesDuJour(antibiotique: Antibiotique, jour: string): readonly JourAdministre[] | null {
  if (jour < antibiotique.debut || jour > antibiotique.fin) return null;
  return antibiotique.jours.filter((administre) => administre.jour === jour);
}

/** Événement d'une culture sur l'axe : son prélèvement et chaque version reçue, au jour près. */
export type EvenementCulture = { readonly nature: "PRELEVEMENT" } | { readonly nature: StatutResultat; readonly numero: number };

export function evenementsDuJour(culture: Culture, jour: string): readonly EvenementCulture[] {
  const prelevement: readonly EvenementCulture[] = culture.jourPrelevement === jour ? [{ nature: "PRELEVEMENT" }] : [];
  return [...prelevement, ...culture.versions.filter((version) => version.jourReception === jour)
    .map((version) => ({ nature: version.statut, numero: version.numero }))];
}

/** Mesures d'une série ce jour-là, dans l'ordre des prélèvements. */
export function mesuresDuJour(mesures: readonly Mesure[], jour: string): readonly Mesure[] {
  return mesures.filter((mesure) => mesure.jour === jour);
}
