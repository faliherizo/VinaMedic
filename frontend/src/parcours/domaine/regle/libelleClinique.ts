import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { CodeClinique } from "../modele/Parcours";

/** Libellé traduit d'un code clinique, ou vide s'il n'est pas traduit (aucune correspondance en vigueur) : l'appelant l'annonce. */
export function libelleClinique(code: CodeClinique, langue: string): string | null {
  return Object.keys(code.libelles).length === 0 ? null : libelleTraduit(code.libelles, langue, code.code);
}
