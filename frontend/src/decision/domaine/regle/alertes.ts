import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import {
  estCochee, type LecteurParametres, type Parametre, pageDeLAdresse, repetes, siCochee, siPresent, texteDeLAdresse, valeursRepetees,
} from "../../../commun/domaine/regle/parametresUrl";
import type { Alerte, EtatAlerte, FiltresAlertes, Priorite } from "../modele/Decision";

export const ETATS: readonly EtatAlerte[] = ["NOUVELLE", "VUE", "REPORTEE", "TRAITEE", "IMPERTINENTE"];

/** États d'une alerte encore ouverte : elle attend une décision (fiche de l'usager, actions permises). */
export const ETATS_OUVERTS: readonly EtatAlerte[] = ["NOUVELLE", "VUE", "REPORTEE"];

export const AUCUN_FILTRE: FiltresAlertes = { patientId: "", etats: [], priorites: [], regles: [], unites: [], nouvellesDuJour: false };

function estEtat(valeur: string): valeur is EtatAlerte {
  return (ETATS as readonly string[]).includes(valeur);
}

/** Filtres et page portés par l'adresse de l'écran (VM-26) ; un état inconnu n'est pas retenu, les autres codes vont à l'API. */
export function filtresAlertesDepuisAdresse(parametres: LecteurParametres): { readonly filtres: FiltresAlertes; readonly page: number } {
  return {
    filtres: { patientId: texteDeLAdresse(parametres, "patientId"), etats: valeursRepetees(parametres, "etat").filter(estEtat), priorites: valeursRepetees(parametres, "priorite"),
      regles: valeursRepetees(parametres, "regle"), unites: valeursRepetees(parametres, "unite"),
      nouvellesDuJour: estCochee(parametres, "nouvellesDuJour") },
    page: pageDeLAdresse(parametres),
  };
}

/** Paramètres des filtres, communs à l'adresse de l'écran et à la requête de l'API (`?etat=VUE&etat=REPORTEE`). */
export function parametresDesFiltresAlertes(filtres: FiltresAlertes): readonly Parametre[] {
  return [...siPresent("patientId", filtres.patientId), ...repetes("etat", filtres.etats), ...repetes("priorite", filtres.priorites), ...repetes("regle", filtres.regles),
    ...repetes("unite", filtres.unites), ...siCochee("nouvellesDuJour", filtres.nouvellesDuJour)];
}

/**
 * Priorité lisible sans la couleur (WCAG 1.4.1) : rang et libellé de l'échelle du tenant dans la langue demandée ; une priorité
 * retirée de l'échelle garde son code.
 */
export function libellePriorite(priorite: Alerte["priorite"], echelle: readonly Priorite[], langue: string): string {
  const echelon = echelle.find((candidat) => candidat.code === priorite.code);
  return echelon === undefined ? priorite.code : libelleTraduit(echelon.libelles, langue, echelon.code);
}

/** Nombre d'alertes de la page devenues nouvelles aujourd'hui (annoncé par une région `status`). */
export function nombreNouvellesDuJour(alertes: readonly Alerte[]): number {
  return alertes.filter((alerte) => alerte.estNouvelleDuJour).length;
}

/** Jour ISO (AAAA-MM-JJ) qui suit ce jour : un report vaut au plus tôt pour demain. */
export function lendemain(jour: string): string {
  const date = new Date(`${jour}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() + 1);
  return date.toISOString().slice(0, 10);
}

/** Aujourd'hui dans le fuseau du poste, au format ISO (AAAA-MM-JJ). */
export function aujourdhui(maintenant: Date): string {
  const decalage = maintenant.getTimezoneOffset() * 60_000;
  return new Date(maintenant.getTime() - decalage).toISOString().slice(0, 10);
}

/** Actions permises selon l'état : vue pour une nouvelle ; report et impertinence pour une alerte ouverte. */
export function actionsPermises(alerte: Alerte): { readonly vue: boolean; readonly report: boolean; readonly impertinence: boolean } {
  const ouverte = ETATS_OUVERTS.includes(alerte.etat);
  return { vue: alerte.etat === "NOUVELLE", report: ouverte, impertinence: ouverte };
}
