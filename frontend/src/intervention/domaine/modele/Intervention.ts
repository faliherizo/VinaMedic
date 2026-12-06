import type { Libelles } from "../../../commun/domaine/modele/Libelles";
import type { LieuUsager } from "../../../commun/domaine/modele/LieuUsager";

/** Page d'une liste paginée côté serveur. */
export interface PageDe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Valeur d'un catalogue du tenant (type ou résultat d'intervention) : code enregistré, libellés courants. */
export interface ValeurIntervention {
  readonly code: string;
  readonly libelles: Libelles;
}

/** Valeur proposée à la saisie : seules celles en vigueur se choisissent. */
export interface ValeurProposee extends ValeurIntervention {
  readonly estEnVigueur: boolean;
}

/** Catalogues que le tenant a désignés pour les types et les résultats d'intervention (ADR 0005). */
export interface CataloguesIntervention {
  readonly types: readonly ValeurProposee[];
  readonly resultats: readonly ValeurProposee[];
}

/** Opération consignée à l'historique (invariant du code) : ce n'est ni un type ni un résultat d'intervention. */
export type NatureEntree = "CONSIGNATION" | "SUIVI" | "CORRECTION";

/**
 * Intervention (EF-13) et son état courant, projection de l'historique : type, résultat (`null` : en attente de réponse),
 * recommandation, dernier suivi ; version d'agrégat (ETag, ADR 0040) ; lieu où l'usager séjourne aujourd'hui (VM-27, `null` : sans
 * séjour en cours, hors de la portée de l'utilisateur, ou lecture du détail).
 */
export interface Intervention {
  readonly id: string;
  readonly patientId: string;
  readonly alerteId: string | null;
  readonly du: string;
  readonly type: ValeurIntervention;
  readonly resultat: ValeurIntervention | null;
  readonly recommandation: string;
  readonly consigneeLe: string;
  /** Nom affiché de l'auteur ; `null` si aucun compte ne porte son sujet (« une autre personne »). */
  readonly consigneePar: string | null;
  readonly dernierSuiviDu: string | null;
  readonly entrees: number;
  readonly version: number;
  readonly lieu: LieuUsager | null;
}

/** Entrée de l'historique (ajout seul) : datée, nommée, avec les valeurs qu'elle porte. */
export interface EntreeHistorique {
  readonly rang: number;
  readonly nature: NatureEntree;
  readonly datee: string;
  readonly le: string;
  readonly par: string | null;
  readonly type: ValeurIntervention | null;
  readonly resultat: ValeurIntervention | null;
  readonly texte: string | null;
  readonly motif: string | null;
}

/** Intervention et tout son historique. */
export interface InterventionDetaillee extends Intervention {
  readonly historique: readonly EntreeHistorique[];
}

/**
 * Filtres combinés de la liste (EF-04, VM-26) : filtres en ET, valeurs d'un même filtre en OU ; un filtre vide ne restreint rien.
 * La période porte sur la date de l'intervention, bornes incluses (jours ISO, chacun facultatif) ; l'unité est celle où l'usager
 * séjourne aujourd'hui (ADR 0065).
 */
export interface FiltresInterventions {
  readonly patientId: string;
  readonly types: readonly string[];
  readonly resultats: readonly string[];
  readonly unites: readonly string[];
  readonly du: string;
  readonly au: string;
  readonly enAttente: boolean;
}

/** Unité proposée au filtre, avec son installation (deux unités peuvent porter le même nom). */
export interface UniteFiltre {
  readonly id: string;
  readonly nom: string;
  readonly installationNom: string;
}

/** Alerte à laquelle répond une intervention, telle que lue au dépistage : règle, motif et version (If-Match). */
export interface AlerteATraiter {
  readonly id: string;
  readonly patientId: string;
  readonly regle: { readonly code: string; readonly libelles: Libelles };
  readonly motif: { readonly code: string; readonly arguments: Readonly<Record<string, string>> };
  readonly version: number;
}

/** Consignation saisie ; `resultat` vide : en attente de réponse. */
export interface NouvelleIntervention {
  readonly patientId: string;
  readonly alerte: { readonly id: string; readonly version: number } | null;
  readonly type: string;
  readonly recommandation: string;
  readonly resultat: string;
}

/** Suivi daté saisi ; `resultat` vide : aucun résultat obtenu à ce suivi. */
export interface SuiviSaisi {
  readonly date: string;
  readonly commentaire: string;
  readonly resultat: string;
}

/** Correction motivée saisie ; une valeur vide n'est pas corrigée. */
export interface CorrectionSaisie {
  readonly motif: string;
  readonly type: string;
  readonly resultat: string;
  readonly recommandation: string;
}
