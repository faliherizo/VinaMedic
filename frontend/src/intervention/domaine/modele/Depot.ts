/** Où et comment une note signée rejoint le dossier de l'usager (VM-13c, ADR 0060). */
export type StrategieDepot = "AUCUN" | "HL7_MDM" | "RECUPERATION";

export const STRATEGIES_DEPOT: readonly StrategieDepot[] = ["AUCUN", "HL7_MDM", "RECUPERATION"];

export type StatutDepot = "EN_ATTENTE" | "DEPOSE" | "ECHEC";

export const STATUTS_DEPOT: readonly StatutDepot[] = ["EN_ATTENTE", "DEPOSE", "ECHEC"];

/** Moteur d'interface de l'établissement (HL7 seulement). */
export interface DestinationDepot {
  readonly hote: string;
  readonly port: number;
  readonly estTls: boolean;
}

/** Stratégie du tenant et, pour HL7, sa destination. */
export interface ParametresDepot {
  readonly strategie: StrategieDepot;
  readonly destination: DestinationDepot | null;
}

/** Saisie de la stratégie : l'hôte et le port tels que saisis, validés par le serveur. */
export interface SaisieDepot {
  readonly strategie: string;
  readonly hote: string;
  readonly port: string;
  readonly estTls: boolean;
}

/** Dépôt d'une version signée d'une note : jamais de donnée de l'usager. */
export interface Depot {
  readonly id: string;
  readonly noteId: string;
  readonly version: number;
  readonly versionRemplacee: number | null;
  readonly strategie: string;
  readonly statut: string;
  readonly tentatives: number;
  readonly motif: string | null;
  readonly creeLe: string;
  readonly traiteLe: string | null;
}
