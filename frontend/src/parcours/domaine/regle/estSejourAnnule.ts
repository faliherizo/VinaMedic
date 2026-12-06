import type { Sejour } from "../modele/Parcours";

/** VM-20 (ADR 0063) : l'admission annulée (A11) annule le séjour entier ; il n'est alors ni présent ni sorti. */
export function estSejourAnnule(sejour: Pick<Sejour, "mouvements">): boolean {
  const admission = sejour.mouvements[0];
  return admission?.nature === "ADMISSION" && admission.annuleLe !== null;
}
