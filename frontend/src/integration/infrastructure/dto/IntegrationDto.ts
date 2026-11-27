export interface ConnecteurDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly systemeSource: string;
  readonly installationId: string;
  readonly typeDossier: string;
  readonly typeProvincial?: string | null;
  readonly actif: boolean;
}

export interface MessageDto {
  readonly id: string;
  readonly connecteurId: string;
  readonly controle: string;
  readonly evenement: string;
  readonly motif?: string | null;
  readonly recuLe: string;
}

export interface PageMessagesDto {
  readonly elements: readonly MessageDto[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface TypeIdentifiantDto {
  readonly code: string;
  readonly estActif: boolean;
}

export interface IdentifiantCreeDto {
  readonly id: string;
}

export interface EcouteurDto {
  readonly connecteur: string;
  readonly port: number;
  readonly chiffre: boolean;
  readonly mutuel: boolean;
  readonly aLEcoute: boolean;
  readonly connexionsActives: number;
  readonly dernierMessage?: string | null;
}
