import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { FiltresInterventions, ValeurIntervention, ValeurProposee } from "../modele/Intervention";

export const AUCUN_FILTRE: FiltresInterventions = { patientId: "", type: "", resultat: "", enAttente: false };

/** Filtres initiaux de l'écran : l'usager vient de l'adresse (fiche de l'usager, alerte). */
export function filtresDeLUsager(patientId: string | null): FiltresInterventions {
  return { ...AUCUN_FILTRE, patientId: patientId ?? "" };
}

/** Valeurs proposées à la saisie : en vigueur seulement (une valeur retirée reste lisible sur les interventions passées). */
export function valeursEnVigueur(valeurs: readonly ValeurProposee[]): readonly ValeurProposee[] {
  return valeurs.filter((valeur) => valeur.estEnVigueur);
}

/** Libellé d'une valeur dans la langue demandée, sinon son code. */
export function libelleValeur(valeur: ValeurIntervention, langue: string): string {
  return libelleTraduit(valeur.libelles, langue, valeur.code);
}

/** Aujourd'hui dans le fuseau du poste, au format ISO (AAAA-MM-JJ) : date proposée pour un suivi. */
export function aujourdhui(maintenant: Date): string {
  const decalage = maintenant.getTimezoneOffset() * 60_000;
  return new Date(maintenant.getTime() - decalage).toISOString().slice(0, 10);
}

/** Jour ISO (AAAA-MM-JJ) lisible dans la langue de l'interface, sans décalage de fuseau. */
export function jourLisible(jour: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "long", timeZone: "UTC" }).format(new Date(`${jour}T00:00:00Z`));
}
