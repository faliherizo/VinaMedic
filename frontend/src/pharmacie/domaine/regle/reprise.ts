import type { Antimicrobien, Ddd } from "../modele/Antimicrobien";
import type { RepriseProposee } from "../modele/Reprise";

/**
 * Une DDD de l'historique est-elle déjà entrée en vigueur ? Le serveur rend la DDD en vigueur aujourd'hui pour chaque voie : une
 * DDD de la même voie datée au plus tard de celle-ci a pris effet ; une DDD plus récente (ou d'une voie sans DDD en vigueur) est
 * à venir. Le poste ne lit jamais sa propre horloge (son fuseau peut différer de celui du tenant).
 */
export function estEnVigueurOuPassee(antimicrobien: Antimicrobien, ddd: Ddd): boolean {
  const enVigueur = antimicrobien.dddEnVigueur.find((autre) => autre.voie === ddd.voie);
  return enVigueur !== undefined && ddd.effetDu <= enVigueur.effetDu;
}

/**
 * Reprises proposées (ADR 0057) : annuler chaque DDD à venir, corriger chaque DDD qui a pris effet, annuler le retrait de la
 * dernière période s'il est programmé (période close dont la molécule est encore surveillée aujourd'hui).
 */
export function reprisesPossibles(antimicrobien: Antimicrobien): readonly RepriseProposee[] {
  const ddd: RepriseProposee[] = antimicrobien.historiqueDdd.map((valeur) => ({
    nature: estEnVigueurOuPassee(antimicrobien, valeur) ? "CORRECTION_DDD" : "ANNULATION_DDD", ddd: valeur }));
  const fin = antimicrobien.surveillances.at(-1)?.fin ?? null;
  return fin !== null && antimicrobien.estSousSurveillance ? [...ddd, { nature: "ANNULATION_RETRAIT", fin }] : ddd;
}

/** Clé stable d'une proposition (liste React, nom accessible distinct). */
export function cleReprise(proposee: RepriseProposee): string {
  return proposee.nature === "ANNULATION_RETRAIT" ? `${proposee.nature}-${proposee.fin}`
    : `${proposee.nature}-${proposee.ddd.voie}-${proposee.ddd.effetDu}`;
}
