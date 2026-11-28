const FORME = /^(?:<=|>=|<|>|=)?\d+(?:\.\d+)?$/;
const COMPARATEUR = /^(?:<=|>=|<|>|=)/;

type Comparateur = "<=" | ">=" | "<" | ">" | "=" | "";

const SYMBOLES: Readonly<Record<Comparateur, string>> = { "<=": "≤ ", ">=": "≥ ", "<": "< ", ">": "> ", "=": "", "": "" };

/** Mesure d'une sensibilité : chaque élément est nul s'il n'a pas été transmis. */
export interface Mesure {
  readonly valeur: string | null;
  readonly unite: string | null;
  readonly methode: string | null;
}

/**
 * Valeur mesurée (CMI ou diamètre) écrite selon la langue, sans arrondi : `<=0.5` devient « ≤ 0,5 » en fr-CA ; `=1` devient « 1 ».
 * Une valeur d'une autre forme est rendue telle que reçue (jamais devinée).
 */
export function valeurMesuree(valeur: string, langue: string): string {
  if (!FORME.test(valeur)) return valeur;
  // Le motif FORME garantit que le préfixe lu est l'un des comparateurs admis.
  const comparateur = (COMPARATEUR.exec(valeur)?.[0] ?? "") as Comparateur;
  const separateur = (1.5).toLocaleString(langue).charAt(1);
  return `${SYMBOLES[comparateur]}${valeur.slice(comparateur.length).replace(".", separateur)}`;
}

/** Valeur (et son unité) puis méthode, jointes par « · » ; vide si rien n'est transmis. */
export function detailMesure(mesure: Mesure, langue: string): string {
  const quantite = [mesure.valeur === null ? null : valeurMesuree(mesure.valeur, langue), mesure.unite]
    .filter((partie) => partie !== null).join(" ");
  return [quantite, mesure.methode ?? ""].filter((partie) => partie !== "").join(" · ");
}
