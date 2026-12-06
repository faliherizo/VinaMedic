/**
 * Filtres portés par l'adresse d'un écran (EF-04, VM-26) : un rechargement ou un lien partagé rend la même liste, page comprise. Les
 * paramètres de l'écran ont le nom de ceux de l'API ; un filtre à valeurs multiples est un paramètre répété (`?etat=A&etat=B`).
 */

/** Lecture des paramètres d'une adresse (l'objet `URLSearchParams` du navigateur y suffit). */
export interface LecteurParametres {
  get(nom: string): string | null;
  getAll(nom: string): string[];
}

/** Paire (nom, valeur) d'un paramètre, dans l'ordre où l'adresse les porte. */
export type Parametre = readonly [string, string];

/** Borne du contrat des listes : au plus 50 valeurs par filtre (au-delà, l'API refuse en nommant le filtre). */
export const VALEURS_MAXIMUM_PAR_FILTRE = 50;

/** Valeurs d'un paramètre répété, sans espaces autour, sans vide ni doublon, dans l'ordre de l'adresse. */
export function valeursRepetees(parametres: LecteurParametres, nom: string): readonly string[] {
  return [...new Set(parametres.getAll(nom).map((valeur) => valeur.trim()).filter((valeur) => valeur !== ""))];
}

/** Page portée par l'adresse : entier ≥ 1, la première sinon. */
export function pageDeLAdresse(parametres: LecteurParametres): number {
  const page = Number(parametres.get("page") ?? "1");
  return Number.isInteger(page) && page >= 1 ? page : 1;
}

/** Case cochée portée par l'adresse (`?enAttente=true`). */
export function estCochee(parametres: LecteurParametres, nom: string): boolean {
  return parametres.get(nom) === "true";
}

/** Texte unique porté par l'adresse, sans espaces autour ; vide s'il est absent. */
export function texteDeLAdresse(parametres: LecteurParametres, nom: string): string {
  return (parametres.get(nom) ?? "").trim();
}

/** Un paramètre par valeur, dans l'ordre reçu. */
export function repetes(nom: string, valeurs: readonly string[]): readonly Parametre[] {
  return valeurs.map((valeur): Parametre => [nom, valeur]);
}

/** Le paramètre s'il porte une valeur ; aucun sinon (une adresse sans filtre reste courte). */
export function siPresent(nom: string, valeur: string): readonly Parametre[] {
  return valeur === "" ? [] : [[nom, valeur]];
}

/** Case cochée seulement : une case décochée n'apparaît pas dans l'adresse. */
export function siCochee(nom: string, estCoche: boolean): readonly Parametre[] {
  return estCoche ? [[nom, "true"]] : [];
}

/** Page au-delà de la première ; la première n'apparaît pas dans l'adresse. */
export function siPageSuivante(page: number): readonly Parametre[] {
  return page > 1 ? [["page", String(page)]] : [];
}

/** Chaîne de requête des paramètres, encodée. */
export function enRequete(parametres: readonly Parametre[]): string {
  return new URLSearchParams(parametres.map(([nom, valeur]) => [nom, valeur])).toString();
}
