import type { CriteresRapport, FiltresRapport } from "../modele/Rapport";

/** Période et bornes du serveur (ADR 0055). */
export const JOURS_MAXIMAUX = 366;
export const VALEURS_MAXIMALES = 200;
const PREFIXE_FILTRE = "f.";
const JOUR = /^\d{4}-\d{2}-\d{2}$/;

/** Codes des refus de critères : ensemble fermé, chacun traduit par `rapport.erreur.<code>` (EF-01, essai de couverture i18n). */
export type CodeErreurCriteres = "typeRequis" | "periodeInvalide" | "periodeTropLongue" | "tropDeValeurs";

export interface ErreurCriteres {
  readonly champ: string;
  readonly code: CodeErreurCriteres;
}

function jour(date: Date): string {
  return date.toISOString().slice(0, 10);
}

/** Les 30 derniers jours, aujourd'hui compris : période proposée à l'ouverture. */
export function trenteDerniersJours(aujourdhui: Date): { readonly du: string; readonly au: string } {
  const debut = new Date(aujourdhui);
  debut.setUTCDate(debut.getUTCDate() - 29);
  return { du: jour(debut), au: jour(aujourdhui) };
}

/** Valeurs cochées d'un filtre (entrées du formulaire) : textes seulement, sans blancs ni doublons. */
export function valeursCochees(entrees: readonly unknown[]): readonly string[] {
  return [...new Set(entrees.filter((valeur): valeur is string => typeof valeur === "string").map((valeur) => valeur.trim())
    .filter((valeur) => valeur !== ""))];
}

/** Critères portés par l'adresse de l'écran (EF-04) : `type`, `du`, `au`, `regroupement`, filtres répétés `f.<nom>=valeur`. */
export function criteresDepuisUrl(parametres: URLSearchParams, parDefaut: { readonly du: string; readonly au: string }): CriteresRapport {
  const filtres: Record<string, string[]> = {};
  for (const [cle, valeur] of parametres) {
    if (cle.startsWith(PREFIXE_FILTRE)) (filtres[cle.slice(PREFIXE_FILTRE.length)] ??= []).push(valeur);
  }
  return { type: parametres.get("type") ?? "", du: parametres.get("du") ?? parDefaut.du, au: parametres.get("au") ?? parDefaut.au,
    filtres, regroupement: parametres.get("regroupement") ?? "" };
}

/** Paramètres d'adresse des critères : un rapport se partage et se recharge par son URL. */
export function parametresDesCriteres(criteres: CriteresRapport): readonly (readonly [string, string])[] {
  const filtres = Object.entries(criteres.filtres).flatMap(([nom, valeurs]) => valeurs.map((valeur) => [PREFIXE_FILTRE + nom, valeur] as const));
  const regroupement = criteres.regroupement === "" ? [] : [["regroupement", criteres.regroupement] as const];
  return [["type", criteres.type], ["du", criteres.du], ["au", criteres.au], ...regroupement, ...filtres];
}

function erreursDePeriode(du: string, au: string): readonly ErreurCriteres[] {
  if (!JOUR.test(du) || !JOUR.test(au) || au < du) return [{ champ: "periode", code: "periodeInvalide" }];
  const jours = (Date.parse(au) - Date.parse(du)) / 86_400_000;
  return jours >= JOURS_MAXIMAUX ? [{ champ: "periode", code: "periodeTropLongue" }] : [];
}

/** Refus prévus par l'écran avant tout appel : type choisi, période valide d'au plus 366 jours, 200 valeurs par filtre. */
export function erreursDesCriteres(criteres: CriteresRapport): readonly ErreurCriteres[] {
  const type: readonly ErreurCriteres[] = criteres.type === "" ? [{ champ: "type", code: "typeRequis" }] : [];
  const filtres: readonly ErreurCriteres[] = Object.values(criteres.filtres).some((valeurs) => valeurs.length > VALEURS_MAXIMALES)
    ? [{ champ: "filtres", code: "tropDeValeurs" }] : [];
  return [...type, ...erreursDePeriode(criteres.du, criteres.au), ...filtres];
}

/** Filtres retenus pour un type : ceux qu'il admet, non vides. */
export function filtresAdmis(filtres: FiltresRapport, admis: readonly string[]): FiltresRapport {
  return Object.fromEntries(Object.entries(filtres).filter(([nom, valeurs]) => admis.includes(nom) && valeurs.length > 0));
}
