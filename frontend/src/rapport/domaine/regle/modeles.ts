import type { Libelles } from "../../../commun/domaine/modele/Libelles";
import type { CriteresRapport, ModeleRapport, PeriodeModele, TypeRapport } from "../modele/Rapport";

/** Libellés saisis : le français toujours, l'anglais s'il est renseigné. */
export function libellesSaisis(francais: string, anglais: string): Libelles {
  return anglais.trim() === "" ? { "fr-CA": francais.trim() } : { "fr-CA": francais.trim(), "en-CA": anglais.trim() };
}

/** Période saisie : glissante si un nombre de jours est donné, sinon fixe. */
export function periodeSaisie(joursGlissants: string, du: string, au: string): PeriodeModele {
  return joursGlissants.trim() === "" ? { du, au } : { joursGlissants: Number(joursGlissants) };
}

export function estGlissante(periode: PeriodeModele): periode is { readonly joursGlissants: number } {
  return "joursGlissants" in periode;
}

/** Modèles triés par code, comme les rend le serveur. */
export function parCode(modeles: readonly ModeleRapport[]): readonly ModeleRapport[] {
  return [...modeles].sort((un, autre) => un.code.localeCompare(autre.code));
}

/** Critères équivalents d'un modèle au jour donné (période glissante résolue, aujourd'hui compris), pour l'exporter. */
export function criteresDuModele(modele: ModeleRapport, aujourdhui: Date): CriteresRapport {
  const periode = modele.periode;
  if (!estGlissante(periode)) return { type: modele.type, du: periode.du, au: periode.au, filtres: modele.filtres, regroupement: modele.regroupement };
  const debut = new Date(aujourdhui);
  debut.setUTCDate(debut.getUTCDate() - (periode.joursGlissants - 1));
  return { type: modele.type, du: debut.toISOString().slice(0, 10), au: aujourdhui.toISOString().slice(0, 10), filtres: modele.filtres,
    regroupement: modele.regroupement };
}

/** Type sans filtre ni regroupement : celui d'un catalogue vide. */
export const AUCUN_TYPE: TypeRapport = { type: "", filtres: [], regroupements: [] };

/** Type choisi dans le catalogue, sinon le premier, sinon aucun. */
export function typeChoisi(types: readonly TypeRapport[], choisi: string): TypeRapport {
  return types.find((candidat) => candidat.type === choisi) ?? types[0] ?? AUCUN_TYPE;
}
