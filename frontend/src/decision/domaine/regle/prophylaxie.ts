import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { Chirurgie, Periode } from "../modele/Prophylaxie";
import { aujourdhui } from "./alertes";

/** Jours de la période proposée à l'ouverture de l'écran : les 30 derniers jours, aujourd'hui compris. */
export const JOURS_PAR_DEFAUT = 30;

/** Période proposée : des 30 derniers jours jusqu'à aujourd'hui, dans le fuseau du poste. */
export function periodeParDefaut(maintenant: Date): Periode {
  const au = aujourdhui(maintenant);
  const debut = new Date(`${au}T00:00:00Z`);
  debut.setUTCDate(debut.getUTCDate() - (JOURS_PAR_DEFAUT - 1));
  return { du: debut.toISOString().slice(0, 10), au };
}

/** Taux de conformité écrit (jamais la seule couleur, WCAG 1.4.1) : « 87,5 % » selon la langue, « — » sans chirurgie jugée. */
export function tauxLisible(taux: number | null, langue: string): string {
  if (taux === null) return "—";
  return new Intl.NumberFormat(langue, { style: "percent", minimumFractionDigits: 1, maximumFractionDigits: 1 }).format(taux / 100);
}

/** Heure locale de l'établissement (AAAA-MM-JJTHH:MM[:SS]) écrite selon la langue, sans conversion de fuseau. */
export function heureLisible(heure: string, langue: string): string {
  const instant = new Date(`${heure.slice(0, 16)}:00Z`);
  return new Intl.DateTimeFormat(langue, { dateStyle: "medium", timeStyle: "short", timeZone: "UTC" }).format(instant);
}

/** Nom d'un cas pour ses actions : type et heure d'incision (un même libellé ne se répète pas sans contexte, WCAG 2.4.6). */
export function nomDuCas(chirurgie: Chirurgie, langue: string): { readonly type: string; readonly incision: string } {
  return { type: libelleTraduit(chirurgie.type.libelles, langue, chirurgie.type.code), incision: heureLisible(chirurgie.incisionLe, langue) };
}
