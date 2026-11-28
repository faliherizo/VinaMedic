import type { FiltreMultiple, FiltresCumul } from "../modele/AntibiogrammeCumule";

/** Filtres à valeurs multiples, dans l'ordre de l'écran et de l'URL ; mêmes noms que les paramètres de l'API. */
export const FILTRES_MULTIPLES: readonly FiltreMultiple[] = ["installation", "unite", "typeSpecimen", "organisme", "antimicrobien",
  "classeAtc"];

/** Paramètre de requête : nom, valeur (un nom se répète pour chaque valeur d'un filtre multiple). */
export type ParametreRequete = readonly [string, string];

/** Mois couverts par la période proposée à l'ouverture de l'écran. */
const MOIS_PAR_DEFAUT = 12;

/**
 * Paramètres de requête des filtres : `du` et `au`, puis chaque valeur de chaque filtre multiple. Même sérialisation pour l'URL de
 * l'écran et pour l'API : partager l'URL rejoue exactement le même calcul (EF-04).
 */
export function parametresDesFiltres(filtres: FiltresCumul): readonly ParametreRequete[] {
  return [["du", filtres.du], ["au", filtres.au],
    ...FILTRES_MULTIPLES.flatMap((nom) => filtres[nom].map((valeur): ParametreRequete => [nom, valeur]))];
}

/** Chaîne de requête encodée des filtres (sans « ? »), précédée des paramètres `avant` (ex. le format d'un export). */
export function requeteDesFiltres(filtres: FiltresCumul, ...avant: readonly ParametreRequete[]): string {
  return new URLSearchParams([...avant, ...parametresDesFiltres(filtres)].map(([nom, valeur]) => [nom, valeur])).toString();
}

/** Filtres lus depuis des paramètres (URL ou formulaire) : `lire` rend toutes les valeurs d'un nom, aucune s'il est absent. */
export function filtresDesParametres(lire: (nom: string) => readonly string[]): FiltresCumul {
  const valeurs = (nom: FiltreMultiple) => lire(nom).filter((valeur) => valeur !== "");
  return { du: lire("du")[0] ?? "", au: lire("au")[0] ?? "", installation: valeurs("installation"), unite: valeurs("unite"),
    typeSpecimen: valeurs("typeSpecimen"), organisme: valeurs("organisme"), antimicrobien: valeurs("antimicrobien"),
    classeAtc: valeurs("classeAtc") };
}

/** Vrai si aucune borne de la période n'est donnée : l'écran propose alors la période par défaut. */
export function estSansPeriode(filtres: FiltresCumul): boolean {
  return filtres.du === "" && filtres.au === "";
}

function dateIso(annee: number, mois: number, jour: number): string {
  const date = new Date(annee, mois, jour);
  const deux = (nombre: number) => String(nombre).padStart(2, "0");
  return `${String(date.getFullYear())}-${deux(date.getMonth() + 1)}-${deux(date.getDate())}`;
}

/**
 * Période proposée à l'ouverture : les douze derniers mois complets, du premier jour du mois d'il y a douze mois au dernier jour
 * du mois précédent (le mois en cours, incomplet, fausserait la comparaison d'une période à l'autre). `aujourdhui` est fourni par
 * l'appelant : aucune horloge n'est lue ici.
 */
export function periodeParDefaut(aujourdhui: Date): { readonly du: string; readonly au: string } {
  const annee = aujourdhui.getFullYear();
  const mois = aujourdhui.getMonth();
  return { du: dateIso(annee, mois - MOIS_PAR_DEFAUT, 1), au: dateIso(annee, mois, 0) };
}
