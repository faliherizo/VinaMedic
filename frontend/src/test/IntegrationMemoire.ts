import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { IntegrationGateway } from "../integration/application/port/IntegrationGateway";
import type {
  Connecteur, Ecouteur, InstallationEmettrice, LotMigration, MessageEnException, NouveauConnecteur, PageExceptions, PageLots,
  ResultatRejeu,
} from "../integration/domaine/modele/Integration";

/** Doublure en mémoire : mêmes refus que l'API (400 par champ, 409) ; exceptions paginées par deux. */
export class IntegrationMemoire implements IntegrationGateway {
  private connecteurs: Connecteur[];
  private exceptions: MessageEnException[];
  private compteur = 0;
  /** Messages sortis de la file par un rejeu réussi : un second rejeu est refusé (409), comme pour l'API. */
  private readonly traites = new Set<string>();
  /** Issue du prochain rejeu (VM-04) ; par défaut, la correction a suffi et le message est traité. */
  issueRejeu: ResultatRejeu = { statut: "TRAITE", motif: null, estDoublon: false };

  constructor(connecteurs: readonly Connecteur[] = [], exceptions: readonly MessageEnException[] = [],
    private readonly installations: readonly InstallationEmettrice[] = [], private readonly types: readonly string[] = []) {
    this.connecteurs = [...connecteurs];
    this.exceptions = [...exceptions];
  }

  listerConnecteurs(): Promise<readonly Connecteur[]> {
    return Promise.resolve([...this.connecteurs]);
  }

  creerConnecteur(nouveau: NouveauConnecteur): Promise<string> {
    const erreurs = [
      ...(/^[A-Z0-9][A-Z0-9_-]{0,29}$/.test(nouveau.code) ? [] : [{ champ: "code", code: "integration.connecteur.code-invalide" }]),
      ...(nouveau.installationId === "" ? [{ champ: "installationId", code: "integration.connecteur.installation-inconnue" }] : []),
    ];
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", erreurs));
    if (this.connecteurs.some((connecteur) => connecteur.code === nouveau.code)) {
      return Promise.reject(new ErreurApi(409, "integration.connecteur.code-deja-utilise"));
    }
    this.compteur += 1;
    const id = `c-${String(this.compteur)}`;
    this.connecteurs.push({ id, code: nouveau.code, nom: nouveau.nom, systemeSource: nouveau.systemeSource,
      installationId: nouveau.installationId, typeDossier: nouveau.typeDossier,
      typeProvincial: nouveau.typeProvincial === "" ? null : nouveau.typeProvincial, estActif: true });
    return Promise.resolve(id);
  }

  changerEtat(id: string, actif: boolean): Promise<void> {
    this.connecteurs = this.connecteurs.map((connecteur) => (connecteur.id === id ? { ...connecteur, estActif: actif } : connecteur));
    return Promise.resolve();
  }

  listerExceptions(page: number): Promise<PageExceptions> {
    return Promise.resolve({ elements: this.exceptions.slice((page - 1) * 2, page * 2), page,
      totalPages: Math.ceil(this.exceptions.length / 2), total: this.exceptions.length });
  }

  /**
   * Mêmes refus que l'API (VM-04, CA-5) : message inconnu (404), déjà traité, contenu non conservé ou connecteur désactivé (409).
   * Un message resté en exception garde sa place dans la file avec le nouveau motif.
   */
  rejouer(id: string): Promise<ResultatRejeu> {
    if (this.traites.has(id)) return Promise.reject(new ErreurApi(409, "integration.message.non-rejouable"));
    const message = this.exceptions.find((candidat) => candidat.id === id);
    if (message === undefined) return Promise.reject(new ErreurApi(404, "integration.message.introuvable"));
    if (!message.estRejouable) return Promise.reject(new ErreurApi(409, "integration.message.contenu-non-conserve"));
    if (this.connecteurs.some((connecteur) => connecteur.id === message.connecteurId && !connecteur.estActif)) {
      return Promise.reject(new ErreurApi(409, "integration.connecteur.desactive"));
    }
    const issue = this.issueRejeu;
    this.exceptions = issue.statut === "EXCEPTION"
      ? this.exceptions.map((candidat) => (candidat.id === id ? { ...candidat, motif: issue.motif ?? candidat.motif } : candidat))
      : this.exceptions.filter((candidat) => candidat.id !== id);
    if (issue.statut !== "EXCEPTION") this.traites.add(id);
    return Promise.resolve(issue);
  }

  listerInstallations(): Promise<readonly InstallationEmettrice[]> {
    return Promise.resolve(this.installations);
  }

  listerTypesIdentifiant(): Promise<readonly string[]> {
    return Promise.resolve(this.types);
  }

  /** Lots chargés (ST-10) : un message par ligne commençant par MSH ; un message sans « ADT » est rejeté comme illisible. */
  lots: LotMigration[] = [];
  /** Écouteurs MLLP déclarés (ST-15) ; aucun par défaut, comme une installation sans MLLP. */
  ecouteurs: Ecouteur[] = [];

  chargerLot(connecteur: string, contenu: string): Promise<LotMigration> {
    const messages = contenu.split(/[\r\n]+/).filter((ligne) => ligne.startsWith("MSH"));
    if (messages.length === 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "contenu", code: "integration.lot.vide" }]));
    const rejetes = messages.filter((message) => !message.includes("ADT"));
    const lot: LotMigration = { id: `l-${String(this.lots.length + 1)}`, connecteur, chargeLe: "2026-11-18T13:00:00Z", lus: messages.length,
      traites: messages.length - rejetes.length, sansEffet: 0, doublons: 0, rejetes: rejetes.length,
      tauxRejet: Math.round((rejetes.length * 10000) / messages.length) / 100,
      causes: rejetes.length === 0 ? [] : [{ code: "integration.message.illisible", nombre: rejetes.length, echantillons: ["sans-controle"] }] };
    this.lots.unshift(lot);
    return Promise.resolve(lot);
  }

  /** Simule un refus de lecture des rapports de lots. */
  estLotsRefuses = false;

  listerLots(page: number): Promise<PageLots> {
    if (this.estLotsRefuses) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    return Promise.resolve({ elements: this.lots.slice((page - 1) * 20, page * 20), page, totalPages: Math.ceil(this.lots.length / 20),
      total: this.lots.length });
  }

  listerEcouteurs(): Promise<readonly Ecouteur[]> {
    return Promise.resolve([...this.ecouteurs]);
  }
}

