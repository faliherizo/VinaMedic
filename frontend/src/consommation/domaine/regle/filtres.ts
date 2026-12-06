import { VALEURS_MAXIMUM_PAR_FILTRE } from "../../../commun/domaine/regle/parametresUrl";
import type { AxeRegroupement, FiltresConsommation } from "../modele/Consommation";
import type { ErreurSaisie, Periode } from "../modele/ErreurSaisie";
import { jourDe, joursDeLaPeriode } from "./periode";

/** Axes dans l'ordre des lignes rendues par l'API (installation, unité, molécule, classe ATC, voie, médecin) : ordre des colonnes. */
export const AXES: readonly AxeRegroupement[] = ["INSTALLATION", "UNITE", "MOLECULE", "CLASSE_ATC", "VOIE", "MEDECIN"];

/** Bornes du contrat (VM-07 §5, API4) : période d'au plus 366 jours ; au plus 50 valeurs par filtre (borne commune des listes). */
export const JOURS_MAXIMUM_PERIODE = 366;

/** Préfixe ATC de 1 à 7 caractères, niveau par niveau (J, J01, J01D, J01DD, J01DD04). */
const PREFIXE_ATC = /^[A-Z]([0-9]{2}([A-Z]([A-Z]([0-9]{2})?)?)?)?$/;

/** Identifiant de médecin prescripteur, comme l'API le borne (VM-18) : 1 à 60 caractères, lettres, chiffres, « _ », « . », « - ». */
const IDENTIFIANT_MEDECIN = /^[A-Za-z0-9][A-Za-z0-9_.-]{0,59}$/;

/** Nom de chaque filtre répétable dans l'URL de l'écran comme dans celle de l'API (paramètres identiques). */
const PARAMETRES_REPETABLES = [
  ["installation", "installations"], ["unite", "unites"], ["molecule", "molecules"], ["classeAtc", "classesAtc"], ["voie", "voies"],
  ["medecin", "medecins"],
] as const;

/** Lecture des paramètres d'une URL (l'objet `URLSearchParams` du navigateur y suffit). */
export interface LecteurParametres {
  get(nom: string): string | null;
  getAll(nom: string): string[];
}

function sansDoublon(valeurs: readonly string[]): readonly string[] {
  return [...new Set(valeurs.map((valeur) => valeur.trim()).filter((valeur) => valeur !== ""))];
}

function estAxe(valeur: string): valeur is AxeRegroupement {
  return (AXES as readonly string[]).includes(valeur);
}

/** Axes connus, sans doublon, dans l'ordre des colonnes ; une valeur inconnue n'est pas un axe. */
export function axesRetenus(valeurs: readonly string[]): readonly AxeRegroupement[] {
  const demandes = new Set(valeurs.filter(estAxe));
  return AXES.filter((axe) => demandes.has(axe));
}

/** Page saisie dans l'URL : entier ≥ 1, la première sinon. */
function pageDe(texte: string | null): number {
  const page = Number(texte ?? "1");
  return Number.isInteger(page) && page >= 1 ? page : 1;
}

/** Préfixes ATC d'une saisie libre (espaces, virgules ou points-virgules entre eux), en majuscules, sans doublon. */
export function classesAtcSaisies(texte: string): readonly string[] {
  return sansDoublon(texte.toUpperCase().split(/[\s,;]+/));
}

/** Identifiants de médecin d'une saisie libre (espaces, virgules ou points-virgules entre eux), sans doublon, casse conservée. */
export function medecinsSaisis(texte: string): readonly string[] {
  return sansDoublon(texte.split(/[\s,;]+/));
}

/** Filtres portés par l'URL ; une période absente est celle proposée par défaut. */
export function filtresDepuisUrl(parametres: LecteurParametres, parDefaut: Periode): FiltresConsommation {
  const repetes = Object.fromEntries(PARAMETRES_REPETABLES.map(([nom, champ]) => [champ, sansDoublon(parametres.getAll(nom))])) as
    Pick<FiltresConsommation, "installations" | "unites" | "molecules" | "classesAtc" | "voies" | "medecins">;
  return {
    du: parametres.get("du") ?? parDefaut.du, au: parametres.get("au") ?? parDefaut.au, ...repetes,
    classesAtc: sansDoublon(repetes.classesAtc.map((classe) => classe.toUpperCase())),
    regrouperPar: axesRetenus(parametres.getAll("regrouperPar")), page: pageDe(parametres.get("page")),
  };
}

/** Paramètres répétés (`?unite=a&unite=b`), communs à l'URL de l'écran et à celle de l'API. */
export function parametresDesFiltres(filtres: FiltresConsommation): [string, string][] {
  return [
    ["du", filtres.du], ["au", filtres.au],
    ...PARAMETRES_REPETABLES.flatMap(([nom, champ]) => filtres[champ].map((valeur): [string, string] => [nom, valeur])),
    ...filtres.regrouperPar.map((axe): [string, string] => ["regrouperPar", axe]),
    ["page", String(filtres.page)],
  ];
}

function erreurDeDate(champ: "du" | "au", texte: string): ErreurSaisie | null {
  if (texte.trim() === "") return { champ, code: "dateRequise" };
  return jourDe(texte) === null ? { champ, code: "dateInvalide" } : null;
}

function erreurDePeriode(filtres: FiltresConsommation): ErreurSaisie | null {
  const du = jourDe(filtres.du);
  const au = jourDe(filtres.au);
  if (du === null || au === null) return null;
  if (au < du) return { champ: "au", code: "periodeInversee" };
  return joursDeLaPeriode(du, au) > JOURS_MAXIMUM_PERIODE ? { champ: "au", code: "periodeTropLongue" } : null;
}

/**
 * Refus prévisibles, nommant le filtre comme l'API (CA-7) : dates requises et valides, période dans l'ordre et d'au plus 366 jours,
 * préfixes ATC et identifiants de médecin bien formés, au plus 50 valeurs par filtre. Aucune requête n'est envoyée tant qu'il en reste.
 */
export function erreursDesFiltres(filtres: FiltresConsommation): readonly ErreurSaisie[] {
  const tropDeValeurs = PARAMETRES_REPETABLES.filter(([, champ]) => filtres[champ].length > VALEURS_MAXIMUM_PAR_FILTRE)
    .map(([nom]): ErreurSaisie => ({ champ: nom, code: "tropDeValeurs" }));
  const atcInvalide: readonly ErreurSaisie[] = filtres.classesAtc.some((classe) => !PREFIXE_ATC.test(classe))
    ? [{ champ: "classeAtc", code: "classeAtcInvalide" }] : [];
  const medecinInvalide: readonly ErreurSaisie[] = filtres.medecins.some((medecin) => !IDENTIFIANT_MEDECIN.test(medecin))
    ? [{ champ: "medecin", code: "medecinInvalide" }] : [];
  return [erreurDeDate("du", filtres.du), erreurDeDate("au", filtres.au), erreurDePeriode(filtres), ...atcInvalide, ...medecinInvalide,
    ...tropDeValeurs]
    .filter((erreur): erreur is ErreurSaisie => erreur !== null);
}
