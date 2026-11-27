import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { SexePatient } from "../modele/Patient";

/** « CODE — libellé » du sexe dans la langue demandée ; une valeur absente du catalogue désigné garde son identifiant. */
export function libelleSexe(sexes: readonly SexePatient[], id: string, langue: string): string {
  const sexe = sexes.find((candidat) => candidat.id === id);
  return sexe === undefined ? id : `${sexe.code} — ${libelleTraduit(sexe.libelles, langue, sexe.code)}`;
}
