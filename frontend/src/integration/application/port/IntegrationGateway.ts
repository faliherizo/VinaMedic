import type {
  Connecteur, Ecouteur, InstallationEmettrice, LotMigration, NouveauConnecteur, PageExceptions, PageLots, ResultatRejeu,
} from "../../domaine/modele/Integration";

/** Connecteurs du tenant et file des messages en exception (ST-01, UI-29 et UI-23). */
export interface IntegrationGateway {
  listerConnecteurs(): Promise<readonly Connecteur[]>;
  creerConnecteur(nouveau: NouveauConnecteur): Promise<string>;
  changerEtat(connecteur: string, actif: boolean): Promise<void>;
  listerExceptions(page: number): Promise<PageExceptions>;
  /** Retraite tel que reçu un message en exception dont le contenu est conservé (VM-04, CA-5). */
  rejouer(message: string): Promise<ResultatRejeu>;
  /** Installations du tenant proposées comme émettrices. */
  listerInstallations(): Promise<readonly InstallationEmettrice[]>;
  /** Codes des types d'identifiant actifs du tenant (ST-13). */
  listerTypesIdentifiant(): Promise<readonly string[]>;
  /** Rejoue un lot de messages HL7 par ce connecteur et rend son rapport de réconciliation (ST-10). */
  chargerLot(connecteur: string, contenu: string): Promise<LotMigration>;
  listerLots(page: number): Promise<PageLots>;
  /** Écouteurs MLLP des connecteurs du tenant (ST-15), en nombre borné par l'installation. */
  listerEcouteurs(): Promise<readonly Ecouteur[]>;
}
