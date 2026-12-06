import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import {
  estCochee, type LecteurParametres, type Parametre, pageDeLAdresse, repetes, siCochee, siPresent, texteDeLAdresse, valeursRepetees,
} from "../../../commun/domaine/regle/parametresUrl";
import type { FiltresInterventions, ValeurIntervention, ValeurProposee } from "../modele/Intervention";

export const AUCUN_FILTRE: FiltresInterventions = { patientId: "", types: [], resultats: [], unites: [], du: "", au: "", enAttente: false };

const JOUR_ISO = /^\d{4}-\d{2}-\d{2}$/;

/**
 * Filtres et page portés par l'adresse de l'écran (VM-26) ; l'usager vient de la fiche de l'usager ou d'une alerte. Les codes sont
 * transmis tels quels : l'API refuse en nommant le champ ce qu'elle ne peut pas lire.
 */
export function filtresInterventionsDepuisAdresse(parametres: LecteurParametres): {
  readonly filtres: FiltresInterventions; readonly page: number;
} {
  return {
    filtres: { patientId: texteDeLAdresse(parametres, "patientId"), types: valeursRepetees(parametres, "type"),
      resultats: valeursRepetees(parametres, "resultat"), unites: valeursRepetees(parametres, "unite"),
      du: texteDeLAdresse(parametres, "du"), au: texteDeLAdresse(parametres, "au"), enAttente: estCochee(parametres, "enAttente") },
    page: pageDeLAdresse(parametres),
  };
}

/** Paramètres des filtres, communs à l'adresse de l'écran et à la requête de l'API (`?type=ARRET&type=DESESCALADE`). */
export function parametresDesFiltresInterventions(filtres: FiltresInterventions): readonly Parametre[] {
  return [...siPresent("patientId", filtres.patientId), ...repetes("type", filtres.types), ...repetes("resultat", filtres.resultats),
    ...repetes("unite", filtres.unites), ...siPresent("du", filtres.du), ...siPresent("au", filtres.au),
    ...siCochee("enAttente", filtres.enAttente)];
}

/** Période saisie dans l'ordre (une date absente ou illisible est laissée au contrôle de l'API, qui nomme le champ) ? */
export function estPeriodeInversee(filtres: Pick<FiltresInterventions, "du" | "au">): boolean {
  return JOUR_ISO.test(filtres.du) && JOUR_ISO.test(filtres.au) && filtres.au < filtres.du;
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
