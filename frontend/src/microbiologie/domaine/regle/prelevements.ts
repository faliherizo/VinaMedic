import type { Antibiogramme } from "../modele/Antibiogramme";

/**
 * Dates de prélèvement (jour local `AAAA-MM-JJ`) des antibiogrammes, version courante de chacun, sans doublon, la plus récente
 * d'abord : candidates à la date d'un épisode infectieux (VM-07, EF-26).
 */
export function datesDePrelevement(antibiogrammes: readonly Antibiogramme[]): readonly string[] {
  const dates = antibiogrammes.flatMap((antibiogramme) => antibiogramme.versions.slice(-1).map((version) => version.preleveLe.slice(0, 10)));
  return [...new Set(dates)].sort().reverse();
}
