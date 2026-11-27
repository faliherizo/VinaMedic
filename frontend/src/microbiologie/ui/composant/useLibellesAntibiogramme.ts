import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { AntimicrobienTeste, OrganismeIsole, Sensibilite } from "../../domaine/modele/Antibiogramme";
import { detailMesure } from "../../domaine/regle/valeurMesuree";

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

export function useLibellesAntibiogramme(): LibellesAntibiogramme {
  const { t, i18n } = useTranslation();
  const langue = i18n.language;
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
