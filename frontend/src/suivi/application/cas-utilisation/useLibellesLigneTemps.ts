import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { Antibiotique, Mesure, ValeurNommee } from "../../domaine/modele/LigneTemps";

/** Traduction d'une clé dans la langue courante, fournie par l'interface (la couche application ne connaît pas i18next). */
export type Traduire = (cle: string) => string;

/** Textes de la ligne du temps dans la langue courante : jamais une cellule vide de sens, jamais la seule couleur. */
export interface LibellesLigneTemps {
  /** Libellé d'une valeur de catalogue, ou le texte de repli si le tenant l'a retirée. */
  readonly valeur: (valeur: ValeurNommee, repli: string) => string;
  /** Antibiotique et voie, en toutes lettres (« Pipéracilline-tazobactam IV »). */
  readonly antibiotique: (antibiotique: Antibiotique) => string;
  /** Antibiotique et voie, abrégés pour l'axe (« PIP-TAZO IV »). */
  readonly antibiotiqueAbrege: (antibiotique: Antibiotique) => string;
  /** Valeur reçue (comparateur compris) et unité (« < 5 mg/L »). */
  readonly mesure: (mesure: Mesure) => string;
  readonly jourCourt: (jour: string) => string;
  readonly jourLong: (jour: string) => string;
  readonly nombre: (nombre: number) => string;
}

const COMPARATEURS: Readonly<Record<string, string>> = { "<=": "≤ ", ">=": "≥ ", "<": "< ", ">": "> ", "=": "" };

/** Libellés de la ligne du temps pour cette langue, à partir de la traduction que fournit l'interface. */
export function useLibellesLigneTemps(t: Traduire, langue: string): LibellesLigneTemps {
  const court = new Intl.DateTimeFormat(langue, { day: "numeric", month: "short", timeZone: "UTC" });
  const long = new Intl.DateTimeFormat(langue, { weekday: "long", day: "numeric", month: "long", year: "numeric", timeZone: "UTC" });
  const nombres = new Intl.NumberFormat(langue, { maximumFractionDigits: 4 });
  const nomAntibiotique = (antibiotique: Antibiotique) => libelleTraduit(antibiotique.antimicrobien.libelles, langue,
    antibiotique.antimicrobien.code ?? t("suivi.antibiotiqueRetire"));
  return {
    valeur: (valeur, repli) => libelleTraduit(valeur.libelles, langue, valeur.code ?? repli),
    antibiotique: (antibiotique) => `${nomAntibiotique(antibiotique)} ${antibiotique.voie}`,
    antibiotiqueAbrege: (antibiotique) => `${antibiotique.antimicrobien.abreviation ?? antibiotique.antimicrobien.code
      ?? nomAntibiotique(antibiotique)} ${antibiotique.voie}`,
    mesure: (mesure) => {
      const comparateur = /^(<=|>=|<|>|=)/.exec(mesure.valeur)?.[0] ?? "";
      const texte = `${COMPARATEURS[comparateur] ?? ""}${nombres.format(mesure.nombre)}`;
      return mesure.unite === null ? texte : `${texte} ${mesure.unite}`;
    },
    jourCourt: (jour) => court.format(new Date(`${jour}T00:00:00Z`)),
    jourLong: (jour) => long.format(new Date(`${jour}T00:00:00Z`)),
    nombre: (nombre) => nombres.format(nombre),
  };
}
