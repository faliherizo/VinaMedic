import { ErreurApi, type ConflitVersion } from "../commun/domaine/erreur/ErreursApi";
import { TAILLE_PAGE, decouper } from "../commun/domaine/regle/pagination";
import type { InterventionGateway } from "../intervention/application/port/InterventionGateway";
import type {
  AlerteATraiter, CataloguesIntervention, CorrectionSaisie, EntreeHistorique, FiltresInterventions, Intervention,
  InterventionDetaillee, NouvelleIntervention, PageDe, SuiviSaisi, UniteFiltre, ValeurIntervention,
} from "../intervention/domaine/modele/Intervention";

export const CATALOGUES: CataloguesIntervention = {
  types: [{ code: "DESESCALADE", libelles: { "fr-CA": "Désescalade", "en-CA": "De-escalation" }, estEnVigueur: true },
    { code: "ARRET", libelles: { "fr-CA": "Arrêt du traitement", "en-CA": "Treatment stop" }, estEnVigueur: true },
    { code: "ANCIEN", libelles: { "fr-CA": "Type retiré" }, estEnVigueur: false }],
  resultats: [{ code: "ACCEPTEE", libelles: { "fr-CA": "Acceptée", "en-CA": "Accepted" }, estEnVigueur: true },
    { code: "REFUSEE", libelles: { "fr-CA": "Refusée", "en-CA": "Declined" }, estEnVigueur: true }],
};

const AUTRUI: ConflitVersion = { auteur: "Pharm. Bruno Gagnon", modifieLe: "2026-11-28T14:00:00Z" };
const AUTEUR = "Pharm. Léa Roy";
const MAINTENANT = "2026-11-28T15:00:00Z";
const AUJOURDHUI = "2026-11-28";

function refus(champ: string, code: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]));
}

function valeur(code: string, valeurs: readonly ValeurIntervention[]): ValeurIntervention | null {
  return valeurs.find((candidate) => candidate.code === code) ?? null;
}

/**
 * Doublure en mémoire des interventions (VM-12) : mêmes refus que l'API pour les cas exercés par les écrans — code absent du
 * catalogue, texte vide, version dépassée de l'intervention ou de l'alerte (409 nommant l'auteur), correction sans effet ; en
 * réponse à une alerte, personne sans permission de traiter les alertes (403, vérifiée en premier) puis alerte inconnue (404).
 */
/** « Ou » dans un filtre, un filtre vide ne restreignant rien (VM-26). */
function retient(valeurs: readonly string[], valeur: string | undefined): boolean {
  return valeurs.length === 0 || (valeur !== undefined && valeurs.includes(valeur));
}

function retientValeurs(filtres: FiltresInterventions, courante: Intervention): boolean {
  return (filtres.patientId === "" || courante.patientId === filtres.patientId) && retient(filtres.types, courante.type.code)
    && retient(filtres.resultats, courante.resultat?.code) && (!filtres.enAttente || courante.resultat === null);
}

function retientPeriode(filtres: FiltresInterventions, courante: Intervention): boolean {
  return (filtres.du === "" || courante.du >= filtres.du) && (filtres.au === "" || courante.du <= filtres.au);
}

export class InterventionMemoire implements InterventionGateway {
  interventions: InterventionDetaillee[];
  alertes: AlerteATraiter[];
  /** Serveur en erreur : les lectures échouent et les écrans l'annoncent. */
  estEnPanne = false;
  /** La personne porte {@code decision.alertes.traiter} : sans elle, répondre à une alerte est refusé (403). */
  peutTraiterLesAlertes = true;
  /** Unités proposées au filtre (VM-26) et usagers qui y séjournent aujourd'hui (ADR 0065). */
  unites: readonly UniteFiltre[] = [];
  usagersParUnite: Readonly<Record<string, readonly string[]>> = {};

  constructor(interventions: readonly InterventionDetaillee[] = [], alertes: readonly AlerteATraiter[] = []) {
    this.interventions = [...interventions];
    this.alertes = [...alertes];
  }

  /** Une autre session écrit l'intervention (ou l'alerte) : la version lue par l'écran devient dépassée. */
  modifierParAutrui(id: string): void {
    this.interventions = this.interventions.map((courante) => (courante.id === id ? { ...courante, version: courante.version + 1 } : courante));
    this.alertes = this.alertes.map((alerte) => (alerte.id === id ? { ...alerte, version: alerte.version + 1 } : alerte));
  }

  listerInterventions(filtres: FiltresInterventions, numero: number): Promise<PageDe<Intervention>> {
    if (this.estEnPanne) return InterventionMemoire.panne();
    if (filtres.du !== "" && filtres.au !== "" && filtres.au < filtres.du) return refus("au", "intervention.filtre.periode-inversee");
    const usagers = filtres.unites.flatMap((unite) => this.usagersParUnite[unite] ?? []);
    const retenues = this.interventions.filter((courante) => retientValeurs(filtres, courante)
      && (filtres.unites.length === 0 || usagers.includes(courante.patientId)) && retientPeriode(filtres, courante));
    const { visibles, totalPages } = decouper(retenues, numero, TAILLE_PAGE);
    return Promise.resolve({ elements: visibles, page: numero, totalPages, total: retenues.length });
  }

  listerUnitesFiltre(): Promise<readonly UniteFiltre[]> {
    return Promise.resolve(this.unites);
  }

  lireIntervention(id: string): Promise<InterventionDetaillee> {
    const trouvee = this.interventions.find((candidate) => candidate.id === id);
    return trouvee === undefined ? Promise.reject(new ErreurApi(404, "intervention.introuvable")) : Promise.resolve(trouvee);
  }

  listerCatalogues(): Promise<CataloguesIntervention> {
    return this.estEnPanne ? InterventionMemoire.panne() : Promise.resolve(CATALOGUES);
  }

  lireAlerte(id: string): Promise<AlerteATraiter> {
    const alerte = this.alertes.find((candidate) => candidate.id === id);
    return alerte === undefined ? Promise.reject(new ErreurApi(404, "decision.alerte.introuvable")) : Promise.resolve(alerte);
  }

  consigner(nouvelle: NouvelleIntervention): Promise<string> {
    const type = valeur(nouvelle.type, CATALOGUES.types);
    if (type === null) return refus("type", "intervention.type.inconnu");
    if (nouvelle.recommandation.trim() === "") return refus("recommandation", "intervention.recommandation.invalide");
    const alerte = nouvelle.alerte;
    const refusAlerte = alerte === null ? null : this.refusAlerte(alerte.id, alerte.version);
    if (refusAlerte !== null) return Promise.reject(refusAlerte);
    const id = `i-${String(this.interventions.length + 1)}`;
    const resultat = valeur(nouvelle.resultat, CATALOGUES.resultats);
    this.interventions.unshift({ id, patientId: nouvelle.patientId, alerteId: alerte?.id ?? null, du: AUJOURDHUI, type, resultat,
      recommandation: nouvelle.recommandation, consigneeLe: MAINTENANT, consigneePar: AUTEUR, dernierSuiviDu: null, entrees: 1, version: 0, lieu: null,
      historique: [{ rang: 1, nature: "CONSIGNATION", datee: AUJOURDHUI, le: MAINTENANT, par: AUTEUR, type, resultat,
        texte: nouvelle.recommandation, motif: null }] });
    return Promise.resolve(id);
  }

  suivre(id: string, suivi: SuiviSaisi, version: number): Promise<void> {
    if (suivi.date === "" || suivi.date > AUJOURDHUI) return refus("date", "intervention.suivi.date-invalide");
    if (suivi.commentaire.trim() === "") return refus("commentaire", "intervention.commentaire.invalide");
    const resultat = valeur(suivi.resultat, CATALOGUES.resultats);
    return this.ajouter(id, version, { nature: "SUIVI", datee: suivi.date, type: null, resultat, texte: suivi.commentaire, motif: null });
  }

  corriger(id: string, correction: CorrectionSaisie, version: number): Promise<void> {
    if (correction.motif.trim() === "") return refus("motif", "intervention.motif.invalide");
    const type = valeur(correction.type, CATALOGUES.types);
    const resultat = valeur(correction.resultat, CATALOGUES.resultats);
    const texte = correction.recommandation.trim() === "" ? null : correction.recommandation;
    if (type === null && resultat === null && texte === null) return refus("motif", "intervention.correction.sans-effet");
    return this.ajouter(id, version, { nature: "CORRECTION", datee: AUJOURDHUI, type, resultat, texte, motif: correction.motif });
  }

  private ajouter(id: string, version: number, entree: Omit<EntreeHistorique, "rang" | "le" | "par">): Promise<void> {
    const courante = this.interventions.find((candidate) => candidate.id === id);
    if (courante === undefined) return Promise.reject(new ErreurApi(404, "intervention.introuvable"));
    if (courante.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI));
    const ajoutee: EntreeHistorique = { ...entree, rang: courante.entrees + 1, le: MAINTENANT, par: AUTEUR };
    const suivante: InterventionDetaillee = { ...courante, type: entree.type ?? courante.type, resultat: entree.resultat ?? courante.resultat,
      recommandation: entree.nature === "CORRECTION" && entree.texte !== null ? entree.texte : courante.recommandation,
      dernierSuiviDu: entree.nature === "SUIVI" ? entree.datee : courante.dernierSuiviDu, entrees: courante.entrees + 1,
      version: version + 1, historique: [...courante.historique, ajoutee] };
    this.interventions = this.interventions.map((candidate) => (candidate.id === id ? suivante : candidate));
    return Promise.resolve();
  }

  private refusAlerte(id: string, version: number): ErreurApi | null {
    if (!this.peutTraiterLesAlertes) return new ErreurApi(403, "decision.alerte.traitement-interdit");
    const lue = this.alertes.find((candidate) => candidate.id === id);
    if (lue === undefined) return new ErreurApi(404, "decision.alerte.introuvable");
    return lue.version === version ? null : new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI);
  }

  private static panne(): Promise<never> {
    return Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
  }
}
