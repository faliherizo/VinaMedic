import type { Connecteur, Ecouteur, MessageEnException, NouveauConnecteur, ResultatRejeu } from "../../domaine/modele/Integration";
import type { ConnecteurDto, EcouteurDto, MessageDto, ReceptionDto } from "../dto/IntegrationDto";

export function versConnecteur(dto: ConnecteurDto): Connecteur {
  return { id: dto.id, code: dto.code, nom: dto.nom, systemeSource: dto.systemeSource, installationId: dto.installationId,
    typeDossier: dto.typeDossier, typeProvincial: dto.typeProvincial ?? null, estActif: dto.actif };
}

/** Un message en exception porte toujours un motif ; « inconnu » ne devrait jamais s'afficher. */
export function versMessage(dto: MessageDto): MessageEnException {
  return { id: dto.id, connecteurId: dto.connecteurId, controle: dto.controle, evenement: dto.evenement,
    motif: dto.motif ?? "integration.motif-inconnu", recuLe: dto.recuLe, estRejouable: dto.estRejouable === true };
}

export function versResultatRejeu(dto: ReceptionDto): ResultatRejeu {
  return { statut: dto.statut, motif: dto.motif ?? null, estDoublon: dto.doublon };
}

const CHAMPS: readonly (keyof NouveauConnecteur)[] = ["code", "nom", "systemeSource", "installationId", "typeDossier",
  "typeProvincial"];

/** Champs vides absents du corps : le serveur rapporte chaque champ requis manquant. */
export function versDemandeConnecteur(nouveau: NouveauConnecteur): Record<string, string> {
  return Object.fromEntries(CHAMPS.map((champ): [string, string] => [champ, nouveau[champ].trim()]).filter(([, valeur]) => valeur !== ""));
}

export function versEcouteur(dto: EcouteurDto): Ecouteur {
  return { connecteur: dto.connecteur, port: dto.port, estChiffre: dto.chiffre, estMutuel: dto.mutuel, estALEcoute: dto.aLEcoute,
    connexionsActives: dto.connexionsActives, dernierMessage: dto.dernierMessage ?? null };
}
