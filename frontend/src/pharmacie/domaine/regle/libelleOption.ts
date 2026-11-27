import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { OptionCatalogue } from "../modele/Antimicrobien";

/** Libellé d'un code de voie ou d'unité dans la langue de l'interface ; le code lui-même s'il n'est plus proposé. */
export function libelleOption(options: readonly OptionCatalogue[], code: string, langue: string): string {
  const option = options.find((candidate) => candidate.code === code);
  return option === undefined ? code : libelleTraduit(option.libelles, langue, code);
}
