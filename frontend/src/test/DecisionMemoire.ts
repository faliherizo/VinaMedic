import { ErreurApi, type ConflitVersion } from "../commun/domaine/erreur/ErreursApi";
import { TAILLE_PAGE, decouper } from "../commun/domaine/regle/pagination";
import type { DecisionGateway } from "../decision/application/port/DecisionGateway";
import type {
  Alerte, ContenuSaisi, EtatAlerte, FiltresAlertes, NouvelleRegle, OptionsFiltresAlertes, PageDe, Priorite, RegleDepistage, Strategie,
  VersionRegle,
} from "../decision/domaine/modele/Decision";
import type {
  Chirurgie, ConformiteProphylaxie, Periode, SaisieChirurgie, TypeChirurgie,
} from "../decision/domaine/modele/Prophylaxie";

/** Types de chirurgie du tenant de test (catalogue désigné). */
export const TYPES_CHIRURGIE: readonly TypeChirurgie[] = [
  { code: "ORTHO-PTH", libelles: { "fr-CA": "Prothèse totale de hanche", "en-CA": "Total hip replacement" } },
  { code: "CESARIENNE", libelles: { "fr-CA": "Césarienne" } }];

export const PRIORITES: readonly Priorite[] = [{ code: "URGENTE", rang: 1, libelles: { "fr-CA": "Urgente", "en-CA": "Urgent" } },
  { code: "FAIBLE", rang: 2, libelles: { "fr-CA": "Faible", "en-CA": "Low" } }];

export const STRATEGIES: readonly Strategie[] = [{ code: "DUREE_DEPASSEE", nature: "ALERTE", parametres: [
  { nom: "molecules", type: "MOLECULES", estObligatoire: false, minimum: null, maximum: null },
  { nom: "dureeMaxJours", type: "ENTIER", estObligatoire: true, minimum: 1, maximum: 90 }] },
{ code: "PRESCRIPTION_HORS_PARAMETRES", nature: "AVERTISSEMENT", parametres: [
  { nom: "unite", type: "CODE", estObligatoire: true, minimum: null, maximum: null },
  { nom: "doseMax", type: "DECIMAL", estObligatoire: false, minimum: null, maximum: null }] }];

const AUTRUI: ConflitVersion = { auteur: "Pharm. Bruno Gagnon", modifieLe: "2026-11-28T14:00:00Z" };

function refus(champ: string, code: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]));
}

function page<T>(elements: readonly T[], numero: number): PageDe<T> {
  const { visibles, totalPages } = decouper(elements, numero, TAILLE_PAGE);
  return { elements: visibles, page: numero, totalPages, total: elements.length };
}

/**
 * Doublure en mémoire du dépistage (VM-10) : mêmes refus que l'API pour les cas exercés par les écrans — version dépassée
 * (409 nommant l'auteur), report à une date passée, seuil hors bornes, approbation par l'auteur du brouillon.
 */
export class DecisionMemoire implements DecisionGateway {
  alertes: Alerte[];
  regles: RegleDepistage[];
  /** Sujet de la session de test : un brouillon qu'il a rédigé ne peut pas être approuvé par lui. */
  estAuteurDesBrouillons = false;
  /** Serveur en erreur : les lectures des listes échouent et les écrans l'annoncent. */
  estEnPanne = false;
  /** Cas chirurgicaux (VM-11), tous tenants confondus du point de vue de l'écran (un seul tenant de test). */
  chirurgies: Chirurgie[] = [];
  /** Usagers qui séjournent aujourd'hui dans chaque unité (ADR 0065) : le filtre par unité les retient. */
  usagersParUnite: Readonly<Record<string, readonly string[]>> = {};
  /** Choix proposés aux filtres des alertes (VM-26). */
  options: OptionsFiltresAlertes = { unites: [], regles: [] };
  /** Conformité rendue pour toute période (la période demandée y est reportée). */
  conformite: ConformiteProphylaxie = { du: "", au: "", chirurgies: 0, regles: [] };

  constructor(alertes: readonly Alerte[] = [], regles: readonly RegleDepistage[] = []) {
    this.alertes = [...alertes];
    this.regles = [...regles];
  }

  /** Une autre session écrit l'alerte : la version lue par l'écran devient dépassée. */
  modifierParAutrui(id: string): void {
    this.alertes = this.alertes.map((alerte) => (alerte.id === id ? { ...alerte, version: alerte.version + 1 } : alerte));
  }

  listerAlertes(filtres: FiltresAlertes, numero: number): Promise<PageDe<Alerte>> {
    if (this.estEnPanne) return DecisionMemoire.panne();
    const usagers = filtres.unites.flatMap((unite) => this.usagersParUnite[unite] ?? []);
    const retient = (valeurs: readonly string[], valeur: string) => valeurs.length === 0 || valeurs.includes(valeur);
    const retenues = this.alertes.filter((alerte) => filtres.patientId === "" || alerte.patientId === filtres.patientId)
      .filter((alerte) => retient(filtres.etats, alerte.etat) && retient(filtres.priorites, alerte.priorite.code)
      && retient(filtres.regles, alerte.regle.code) && (filtres.unites.length === 0 || usagers.includes(alerte.patientId))
      && (!filtres.nouvellesDuJour || alerte.estNouvelleDuJour))
      .sort((a, b) => a.priorite.rang - b.priorite.rang);
    return Promise.resolve(page(retenues, numero));
  }

  lireOptionsFiltresAlertes(): Promise<OptionsFiltresAlertes> {
    return Promise.resolve(this.options);
  }

  lireAlerte(id: string): Promise<Alerte> {
    const alerte = this.alertes.find((candidate) => candidate.id === id);
    return alerte === undefined ? Promise.reject(new ErreurApi(404, "decision.alerte.introuvable")) : Promise.resolve(alerte);
  }

  lireRegle(id: string): Promise<RegleDepistage> {
    const regle = this.regles.find((candidate) => candidate.id === id);
    return regle === undefined ? Promise.reject(new ErreurApi(404, "decision.regle.introuvable")) : Promise.resolve(regle);
  }

  listerPriorites(): Promise<readonly Priorite[]> {
    return this.estEnPanne ? DecisionMemoire.panne() : Promise.resolve(PRIORITES);
  }

  marquerVue(id: string, version: number): Promise<void> {
    return this.changer(id, version, { etat: "VUE", estNouvelleDuJour: false });
  }

  reporter(id: string, jusquAu: string, version: number): Promise<void> {
    if (jusquAu === "" || jusquAu <= "2026-11-28") return refus("jusquAu", "decision.alerte.report-invalide");
    return this.changer(id, version, { etat: "REPORTEE", reporteeAu: jusquAu, estNouvelleDuJour: false });
  }

  declarerImpertinente(id: string, motif: string, version: number): Promise<void> {
    if (motif.trim() === "") return refus("motif", "decision.alerte.motif-invalide");
    return this.changer(id, version, { etat: "IMPERTINENTE", estNouvelleDuJour: false });
  }

  private changer(id: string, version: number, changement: Partial<Alerte> & { readonly etat: EtatAlerte }): Promise<void> {
    const alerte = this.alertes.find((candidate) => candidate.id === id);
    if (alerte === undefined) return Promise.reject(new ErreurApi(404, "decision.alerte.introuvable"));
    if (alerte.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI));
    this.alertes = this.alertes.map((candidate) => (candidate.id === id ? { ...candidate, ...changement, version: version + 1 } : candidate));
    return Promise.resolve();
  }

  listerStrategies(): Promise<readonly Strategie[]> {
    return Promise.resolve(STRATEGIES);
  }

  listerRegles(numero: number): Promise<PageDe<RegleDepistage>> {
    if (this.estEnPanne) return DecisionMemoire.panne();
    return Promise.resolve(page([...this.regles].sort((a, b) => a.code.localeCompare(b.code)), numero));
  }

  creerRegle(nouvelle: NouvelleRegle): Promise<string> {
    if (!/^[A-Z0-9][A-Z0-9_-]{1,39}$/.test(nouvelle.code)) return refus("code", "decision.regle.code-invalide");
    const erreur = DecisionMemoire.verifier(nouvelle.contenu);
    if (erreur !== null) return erreur;
    const id = `r-${String(this.regles.length + 1)}`;
    this.regles.push({ id, code: nouvelle.code, libelles: { "fr-CA": nouvelle.libelleFrancais }, version: 0,
      versions: [DecisionMemoire.brouillon(1, nouvelle.contenu)] });
    return Promise.resolve(id);
  }

  redigerVersion(id: string, contenu: ContenuSaisi, version: number): Promise<void> {
    const erreur = DecisionMemoire.verifier(contenu);
    if (erreur !== null) return erreur;
    return this.reviser(id, version, (regle) => [...regle.versions, DecisionMemoire.brouillon(regle.versions.length + 1, contenu)]);
  }

  approuverVersion(id: string, numero: number, version: number): Promise<void> {
    if (this.estAuteurDesBrouillons) return Promise.reject(new ErreurApi(422, "decision.regle.approbation-par-l-auteur"));
    return this.reviser(id, version, (regle) => regle.versions.map((courante) => (courante.numero === numero
      ? { ...courante, statut: "APPROUVEE", decidePar: "Approbateur", estEnVigueur: true } : courante)));
  }

  refuserVersion(id: string, numero: number, motif: string, version: number): Promise<void> {
    if (motif.trim() === "") return refus("motif", "decision.regle.motif-invalide");
    return this.reviser(id, version, (regle) => regle.versions.map((courante) => (courante.numero === numero
      ? { ...courante, statut: "REFUSEE", motifRefus: motif, decidePar: "Approbateur" } : courante)));
  }

  private reviser(id: string, version: number, versions: (regle: RegleDepistage) => readonly VersionRegle[]): Promise<void> {
    const regle = this.regles.find((candidate) => candidate.id === id);
    if (regle === undefined) return Promise.reject(new ErreurApi(404, "decision.regle.introuvable"));
    if (regle.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI));
    this.regles = this.regles.map((candidate) => (candidate.id === id ? { ...regle, version: version + 1, versions: versions(regle) }
      : candidate));
    return Promise.resolve();
  }

  /** Un seuil de durée au-delà de 90 jours est refusé en nommant le paramètre, comme le serveur. */
  private static verifier(contenu: ContenuSaisi): Promise<never> | null {
    if (contenu.strategie === "") return refus("strategie", "decision.regle.strategie-inconnue");
    const duree = contenu.parametres["dureeMaxJours"];
    if (duree !== undefined && Number(duree) > 90) return refus("parametres.dureeMaxJours", "decision.parametre.hors-bornes");
    return null;
  }

  listerTypesChirurgie(): Promise<readonly TypeChirurgie[]> {
    return this.estEnPanne ? DecisionMemoire.panne() : Promise.resolve(TYPES_CHIRURGIE);
  }

  listerChirurgiesUsager(patient: string, numero: number): Promise<PageDe<Chirurgie>> {
    if (this.estEnPanne) return DecisionMemoire.panne();
    return Promise.resolve(page(this.chirurgies.filter((chirurgie) => chirurgie.patientId === patient), numero));
  }

  listerChirurgiesPeriode(periode: Periode, numero: number): Promise<PageDe<Chirurgie>> {
    if (this.estEnPanne) return DecisionMemoire.panne();
    return Promise.resolve(page(this.chirurgies.filter((chirurgie) => chirurgie.incisionLe.slice(0, 10) >= periode.du
      && chirurgie.incisionLe.slice(0, 10) <= periode.au), numero));
  }

  lireChirurgie(id: string): Promise<Chirurgie> {
    const chirurgie = this.chirurgies.find((candidate) => candidate.id === id);
    return chirurgie === undefined ? Promise.reject(new ErreurApi(404, "decision.chirurgie.introuvable")) : Promise.resolve(chirurgie);
  }

  /** Mêmes refus que le serveur pour les cas exercés : type hors liste, fin qui ne suit pas l'incision. */
  saisirChirurgie(saisie: SaisieChirurgie): Promise<string> {
    const type = TYPES_CHIRURGIE.find((candidat) => candidat.code === saisie.typeChirurgie);
    if (type === undefined) return refus("typeChirurgie", "decision.chirurgie.type-inconnu");
    if (saisie.incisionLe === "" || saisie.finLe <= saisie.incisionLe) return refus("finLe", "decision.chirurgie.fin-invalide");
    const id = `c-${String(this.chirurgies.length + 1)}`;
    this.chirurgies.push({ id, patientId: saisie.patientId, type, incisionLe: saisie.incisionLe, finLe: saisie.finLe,
      saisiePar: "Pharm. Ève Côté", estAnnulee: false, motifAnnulation: null, version: 0 });
    return Promise.resolve(id);
  }

  annulerChirurgie(id: string, motif: string, version: number): Promise<void> {
    if (motif.trim() === "") return refus("motif", "decision.chirurgie.motif-invalide");
    const chirurgie = this.chirurgies.find((candidate) => candidate.id === id);
    if (chirurgie === undefined) return Promise.reject(new ErreurApi(404, "decision.chirurgie.introuvable"));
    if (chirurgie.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI));
    this.chirurgies = this.chirurgies.map((candidate) => (candidate.id === id
      ? { ...candidate, estAnnulee: true, motifAnnulation: motif, version: version + 1 } : candidate));
    return Promise.resolve();
  }

  /** Une autre session écrit le cas : la version lue par l'écran devient dépassée. */
  modifierChirurgieParAutrui(id: string): void {
    this.chirurgies = this.chirurgies.map((chirurgie) => (chirurgie.id === id ? { ...chirurgie, version: chirurgie.version + 1 } : chirurgie));
  }

  lireConformite(periode: Periode): Promise<ConformiteProphylaxie> {
    if (this.estEnPanne) return DecisionMemoire.panne();
    return Promise.resolve({ ...this.conformite, du: periode.du, au: periode.au });
  }

  private static panne(): Promise<never> {
    return Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
  }

  private static brouillon(numero: number, contenu: ContenuSaisi): VersionRegle {
    return { numero, strategie: contenu.strategie, parametres: contenu.parametres, priorite: contenu.priorite,
      effetDu: contenu.effetDu, suggestion: { "fr-CA": contenu.suggestionFrancais }, delaiRearmementJours: Number(contenu.delaiRearmementJours),
      estActive: contenu.estActive, statut: "BROUILLON", redigePar: "Rédacteur", decidePar: null, motifRefus: null, estEnVigueur: false };
  }
}
