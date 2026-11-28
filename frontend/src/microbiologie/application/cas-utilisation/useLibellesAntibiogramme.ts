import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { AntimicrobienTeste, OrganismeIsole, Sensibilite } from "../../domaine/modele/Antibiogramme";
import { detailMesure } from "../../domaine/regle/valeurMesuree";

/** Traduction d'une clé dans la langue courante, fournie par l'interface (la couche application ne connaît pas i18next). */
export type Traduire = (cle: string) => string;

/** Textes d'un antibiogramme dans la langue courante : jamais une cellule vide, jamais la seule couleur. */
export interface LibellesAntibiogramme {
  readonly organisme: (organisme: OrganismeIsole) => string;
  readonly antibiotique: (antimicrobien: AntimicrobienTeste) => string;
  readonly abreviation: (antimicrobien: AntimicrobienTeste) => string;
  /** « S — Sensible » : la lettre de la norme doublée de son texte. */
  readonly interpretation: (sensibilite: Sensibilite) => string;
  readonly detail: (sensibilite: Sensibilite) => string;
  readonly moment: (instant: string) => string;
}

/** Libellés d'un antibiogramme pour cette langue, à partir de la traduction que fournit l'interface. */
export function useLibellesAntibiogramme(t: Traduire, langue: string): LibellesAntibiogramme {
  const format = new Intl.DateTimeFormat(langue, { dateStyle: "medium", timeStyle: "short" });
  return {
    organisme: (organisme) => libelleTraduit(organisme.libelles, langue,
      organisme.code ?? t("microbiologie.organismeRetire")),
    antibiotique: (antimicrobien) => libelleTraduit(antimicrobien.libelles, langue, antimicrobien.code),
    abreviation: (antimicrobien) => antimicrobien.abreviation ?? antimicrobien.code,
    interpretation: (sensibilite) => `${sensibilite.interpretation} — ${t(`microbiologie.interpretation.${sensibilite.interpretation}`)}`,
    detail: (sensibilite) => detailMesure(sensibilite, langue),
    moment: (instant) => format.format(new Date(instant)),
  };
}
