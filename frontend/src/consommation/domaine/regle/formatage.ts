import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { LieuConsommation, MoleculeConsommation } from "../modele/Consommation";

/** DDD et indicateurs pour 1 000 jours-présence : toujours au centième (arrondi d'affichage ; le serveur arrondit déjà le taux). */
export function formaterCentieme(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(valeur);
}

/** Comptes (jours, administrations) : entiers, séparateur de milliers de la langue. */
export function formaterEntier(valeur: number, langue: string): string {
  return new Intl.NumberFormat(langue, { maximumFractionDigits: 0 }).format(valeur);
}

/** Date ISO `AAAA-MM-JJ` en toutes lettres, sans décalage de fuseau (la date est un jour, pas un instant). */
export function formaterJour(date: string, langue: string): string {
  return new Intl.DateTimeFormat(langue, { dateStyle: "long", timeZone: "UTC" }).format(new Date(`${date}T00:00:00Z`));
}

/** « PTZ — Pipéracilline-tazobactam » : l'abréviation n'est jamais seule, le libellé de la langue la suit. */
export function libelleMolecule(molecule: MoleculeConsommation, langue: string): string {
  const libelle = libelleTraduit(molecule.libelles, langue, molecule.code);
  return molecule.abreviation === null || molecule.abreviation === libelle ? libelle : `${molecule.abreviation} — ${libelle}`;
}

/** Nom d'un lieu, à défaut son code ; nul s'il a été retiré de l'organisation (l'interface l'annonce). */
export function libelleLieu(lieu: LieuConsommation): string | null {
  return lieu.nom ?? lieu.code;
}
