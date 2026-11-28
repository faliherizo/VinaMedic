/** Connecteur d'un système source du tenant (ST-01) : sa configuration est une donnée du tenant, jamais du code. */
export interface Connecteur {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly systemeSource: string;
  readonly installationId: string;
  readonly typeDossier: string;
  readonly typeProvincial: string | null;
  readonly estActif: boolean;
}

/** Champs vides : non renseignés (le serveur explique ce qui manque). */
export interface NouveauConnecteur {
  readonly code: string;
  readonly nom: string;
  readonly systemeSource: string;
  readonly installationId: string;
  readonly typeDossier: string;
  readonly typeProvincial: string;
}

/**
 * Message en exception (UI-23) : en-tête et motif codé, jamais le contenu. `estRejouable` : son contenu est conservé chiffré
 * (VM-04, ADR 0042), l'administrateur peut le rejouer après correction ; sinon, la source doit le renvoyer.
 */
export interface MessageEnException {
  readonly id: string;
  readonly connecteurId: string;
  readonly controle: string;
  readonly evenement: string;
  readonly motif: string;
  readonly recuLe: string;
  readonly estRejouable: boolean;
}

/** Issue du traitement d'un message (réception ou rejeu). */
export type StatutTraitement = "TRAITE" | "SANS_EFFET" | "EXCEPTION";

/** Résultat d'un rejeu (VM-04, CA-5) : le message peut rester en exception, avec un nouveau motif codé. */
export interface ResultatRejeu {
  readonly statut: StatutTraitement;
  readonly motif: string | null;
  readonly estDoublon: boolean;
}

export interface PageExceptions {
  readonly elements: readonly MessageEnException[];
  readonly page: number;
  readonly totalPages: number;
  /** Nombre d'éléments de toutes les pages (indicateurs des maquettes). */
  readonly total: number;
}

/** Installation proposée comme émettrice d'un connecteur. */
export interface InstallationEmettrice {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Rejets d'une cause dans un lot de migration : code stable, nombre, identifiants de contrôle (MSH-10) en échantillon. */
export interface CauseRejet {
  readonly code: string;
  readonly nombre: number;
  readonly echantillons: readonly string[];
}

/** Rapport de réconciliation d'un lot de migration (ST-10) : aucun contenu de message, seulement des volumes et des causes. */
export interface LotMigration {
  readonly id: string;
  readonly connecteur: string;
  readonly chargeLe: string;
  readonly lus: number;
  readonly traites: number;
  readonly sansEffet: number;
  readonly doublons: number;
  readonly rejetes: number;
  readonly tauxRejet: number;
  readonly causes: readonly CauseRejet[];
}

export interface PageLots {
  readonly elements: readonly LotMigration[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Écouteur MLLP d'un connecteur (ST-15, règle 11) : déclaré par l'exploitant, consulté en lecture seule. */
export interface Ecouteur {
  readonly connecteur: string;
  readonly port: number;
  readonly estChiffre: boolean;
  readonly estMutuel: boolean;
  readonly estALEcoute: boolean;
  readonly connexionsActives: number;
  /** Dernier message reçu depuis le démarrage ; null s'il n'y en a pas eu. */
  readonly dernierMessage: string | null;
}
