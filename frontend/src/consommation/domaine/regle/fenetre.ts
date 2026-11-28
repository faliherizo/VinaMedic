import type { FenetreInfection } from "../modele/AntibiotiquesInfection";
import type { ErreurSaisie } from "../modele/ErreurSaisie";
import { jourDe } from "./periode";

/** Durées proposées par l'écran (VM-07 §1), modifiables : 30 jours avant l'épisode, 14 jours de traitement. */
export const JOURS_AVANT_PROPOSES = 30;
export const JOURS_PENDANT_PROPOSES = 14;

/** Bornes de chaque fenêtre (contrat `lireAntibiotiquesInfection`). */
export const JOURS_MINIMUM_FENETRE = 1;
export const JOURS_MAXIMUM_FENETRE = 365;

/** Valeurs telles que saisies dans le formulaire. */
export interface SaisieFenetre {
  readonly episodeLe: string;
  readonly joursAvant: string;
  readonly joursPendant: string;
}

export type ResultatFenetre =
  | { readonly fenetre: FenetreInfection; readonly erreurs: readonly [] }
  | { readonly fenetre: null; readonly erreurs: readonly ErreurSaisie[] };

/** Nombre entier de jours dans les bornes, sinon nul. */
function joursSaisis(texte: string): number | null {
  const jours = Number(texte.trim());
  const estDansLesBornes = jours >= JOURS_MINIMUM_FENETRE && jours <= JOURS_MAXIMUM_FENETRE;
  return texte.trim() !== "" && Number.isInteger(jours) && estDansLesBornes ? jours : null;
}

function erreurDeDate(texte: string): ErreurSaisie | null {
  if (texte.trim() === "") return { champ: "episodeLe", code: "dateRequise" };
  return jourDe(texte) === null ? { champ: "episodeLe", code: "dateInvalide" } : null;
}

/** Fenêtre demandée si la saisie est complète et dans les bornes ; sinon les erreurs, nommant les paramètres de l'API. */
export function fenetreSaisie(saisie: SaisieFenetre): ResultatFenetre {
  const joursAvant = joursSaisis(saisie.joursAvant);
  const joursPendant = joursSaisis(saisie.joursPendant);
  const erreurs = [erreurDeDate(saisie.episodeLe),
    joursAvant === null ? { champ: "joursAvant", code: "joursHorsBornes" } : null,
    joursPendant === null ? { champ: "joursPendant", code: "joursHorsBornes" } : null]
    .filter((erreur): erreur is ErreurSaisie => erreur !== null);
  if (erreurs.length > 0 || joursAvant === null || joursPendant === null) return { fenetre: null, erreurs };
  return { fenetre: { episodeLe: saisie.episodeLe, joursAvant, joursPendant }, erreurs: [] };
}
