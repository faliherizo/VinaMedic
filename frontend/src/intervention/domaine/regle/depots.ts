import type { Depot, SaisieDepot } from "../modele/Depot";

/** Seul un dépôt en échec se rejoue (VM-13c, R-4). */
export function estRejouable(depot: Depot): boolean {
  return depot.statut === "ECHEC";
}

/** Corps de la demande : la destination n'est transmise que pour HL7 ; un port non numérique part vide (le serveur nomme le champ). */
export function demandeDepot(saisie: SaisieDepot): { strategie: string; hote: string | null; port: number | null; estTls: boolean } {
  if (saisie.strategie !== "HL7_MDM") return { strategie: saisie.strategie, hote: null, port: null, estTls: false };
  const port = /^\d{1,5}$/.test(saisie.port.trim()) ? Number(saisie.port.trim()) : null;
  return { strategie: saisie.strategie, hote: saisie.hote.trim() === "" ? null : saisie.hote.trim(), port, estTls: saisie.estTls };
}
