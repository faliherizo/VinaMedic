import type { RapportGateway } from "../rapport/application/port/RapportGateway";
import type { CriteresRapport, FormatExport, ModeleRapport, SaisieModeleRapport, TableauRapport, TypeRapport, ValeurFiltre }
  from "../rapport/domaine/modele/Rapport";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import { ErreurApi, type ConflitVersion } from "../commun/domaine/erreur/ErreursApi";
import { parCode } from "../rapport/domaine/regle/modeles";

const AUTRUI: ConflitVersion = { auteur: "Pharm. Bruno Gagnon", modifieLe: "2026-11-28T14:00:00Z" };
const CODE = /^[A-Z0-9][A-Z0-9_.-]{0,39}$/;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const JOURS_MAXIMAUX = 366;

export const TYPES: readonly TypeRapport[] = [
  { type: "CONSOMMATION", filtres: ["installations", "unites", "molecules", "classesAtc", "medecins"],
    regroupements: ["MOLECULE", "CLASSE_ATC", "UNITE", "INSTALLATION", "MEDECIN"] },
  { type: "ALERTES", filtres: ["regles"], regroupements: ["REGLE"] },
  { type: "INTERVENTIONS", filtres: ["types"], regroupements: ["TYPE_RESULTAT"] },
  { type: "RESISTANCE", filtres: ["organismes", "antimicrobiens"], regroupements: ["ORGANISME_ANTIMICROBIEN"] },
  { type: "CORRELATION", filtres: ["installations", "unites", "molecules", "classesAtc", "organismes", "antimicrobiens", "evenements"],
    regroupements: ["INSTALLATION_TRIMESTRE", "INSTALLATION_MOIS", "UNITE_TRIMESTRE", "UNITE_MOIS"] },
];

export const INTERVENTIONS: TableauRapport = { type: "INTERVENTIONS",
  colonnes: [{ code: "type", nature: "TEXTE" }, { code: "resultat", nature: "TEXTE" }, { code: "nombre", nature: "NOMBRE" }],
  lignes: [["Désescalade", "Acceptée", "4"], ["Désescalade", "En attente de réponse", "2"], ["Arrêt du traitement", "Refusée", "1"]],
  syntheses: [] };

export const CONSOMMATION: TableauRapport = { type: "CONSOMMATION",
  colonnes: [{ code: "molecule", nature: "TEXTE" }, { code: "ddd", nature: "NOMBRE" }, { code: "dotPour1000", nature: "NOMBRE" }],
  lignes: [["Amoxicilline", "1234.5", "41.17"], ["Méropénem", "12.35", ""]], syntheses: [] };

export const CORRELATIONS: TableauRapport = { type: "CORRELATION",
  colonnes: [{ code: "niveau", nature: "TEXTE" }, { code: "periode", nature: "TEXTE" }, { code: "dotPour1000", nature: "NOMBRE" },
    { code: "pourcentageResistant", nature: "NOMBRE" }, { code: "incidencePour10000", nature: "NOMBRE" }, { code: "joursPresence", nature: "NOMBRE" }],
  lignes: [["Hôpital Nord", "2026-T1", "410.5", "12.5", "3.2", "9800"], ["Hôpital Nord", "2026-T2", "385", "", "2.9", "9650"]],
  syntheses: [{ code: "consommation-resistance", valeur: "0.82", points: 12 }, { code: "consommation-evenements", valeur: null, points: 2 },
    { code: "consommation-resistance-decalee", valeur: "0.64", points: 10 }, { code: "consommation-evenements-decalee", valeur: null, points: 1 }] };

/** Valeurs proposées aux filtres de la doublure ; un filtre absent n'est connu d'aucune dimension (400 sur `filtre`). */
export const VALEURS: Readonly<Record<string, readonly ValeurFiltre[]>> = {
  installations: [{ valeur: "11111111-1111-4111-8111-111111111111", libelles: { "fr-CA": "Hôpital Nord" } }],
  unites: [], molecules: [], classesAtc: [], antimicrobiens: [], evenements: [],
  medecins: [{ valeur: "1234567", libelles: { "fr-CA": "Tremblay, Anne (1234567)" } }],
  regles: [{ valeur: "DUREE", libelles: { "fr-CA": "Durée de traitement" } }, { valeur: "DOSE", libelles: { "fr-CA": "Dose" } }],
  organismes: [{ valeur: "22222222-2222-4222-8222-222222222222", libelles: { "fr-CA": "Escherichia coli", "en-CA": "Escherichia coli" } }],
  types: [["DESESCALADE", "Désescalade"], ["ARRET", "Arrêt du traitement"], ["VOIE", "Changement de voie"], ["DOSE", "Ajustement de dose"],
    ["DUREE", "Durée"], ["CONSULTATION", "Consultation"], ["ALLERGIE", "Allergie"], ["DOSAGE", "Dosage sérique"], ["INTERACTION", "Interaction"]]
    .map(([valeur, libelle]) => ({ valeur: valeur ?? "", libelles: { "fr-CA": libelle ?? "" } })),
};

function invalide(champ: string, code: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]));
}

/**
 * Doublure des rapports (VM-15) : mêmes règles observables que l'API — filtre que le type n'admet pas (400 sur `filtres`), code de
 * modèle mal formé ou pris (400, 409), version dépassée (409 nommant l'auteur), modèle introuvable (404), fichier exporté.
 */
export class RapportMemoire implements RapportGateway {
  modeles: ModeleRapport[];
  tableaux: Readonly<Record<string, TableauRapport>> = { INTERVENTIONS, CONSOMMATION, CORRELATION: CORRELATIONS };
  executions: CriteresRapport[] = [];
  exports: { readonly criteres: CriteresRapport; readonly format: FormatExport }[] = [];
  exportsModele: { readonly id: string; readonly format: FormatExport }[] = [];
  valeurs: Readonly<Record<string, readonly ValeurFiltre[]>> = VALEURS;
  estEnPanne = false;
  /** Seul l'export échoue (ex. rapport trop volumineux). */
  estExportEnPanne = false;

  constructor(modeles: readonly ModeleRapport[] = []) {
    this.modeles = [...modeles];
  }

  listerTypes(): Promise<readonly TypeRapport[]> {
    return this.estEnPanne ? Promise.reject(new ErreurApi(500, "commun.erreur-interne")) : Promise.resolve(TYPES);
  }

  executer(criteres: CriteresRapport): Promise<TableauRapport> {
    this.executions.push(criteres);
    if (this.estEnPanne) return Promise.reject(new ErreurApi(422, "rapport.volume-depasse"));
    const admis = TYPES.find((type) => type.type === criteres.type)?.filtres ?? [];
    if (Object.keys(criteres.filtres).some((filtre) => !admis.includes(filtre))) return invalide("filtres", "rapport.filtre.inconnu");
    if ((criteres.filtres["organismes"] ?? []).some((organisme) => !UUID.test(organisme))) {
      return invalide("organismes", "microbiologie.cumul.organisme-invalide");
    }
    return Promise.resolve(this.tableaux[criteres.type] ?? { type: criteres.type, colonnes: INTERVENTIONS.colonnes, lignes: [], syntheses: [] });
  }

  exporter(criteres: CriteresRapport, format: FormatExport): Promise<FichierTelecharge> {
    if (this.estExportEnPanne) return Promise.reject(new ErreurApi(422, "rapport.volume-depasse"));
    this.exports.push({ criteres, format });
    return Promise.resolve({ nom: `rapport-${criteres.type.toLowerCase()}.${format}`, contenu: new Blob(["rapport"]) });
  }

  listerValeursFiltre(filtre: string): Promise<readonly ValeurFiltre[]> {
    const valeurs = this.valeurs[filtre];
    return valeurs === undefined ? invalide("filtre", "rapport.filtre.inconnu") : Promise.resolve(valeurs);
  }

  listerModeles(): Promise<readonly ModeleRapport[]> {
    return this.estEnPanne ? Promise.reject(new ErreurApi(500, "commun.erreur-interne")) : Promise.resolve(parCode(this.modeles));
  }

  creerModele(saisie: SaisieModeleRapport): Promise<void> {
    if (!CODE.test(saisie.code)) return invalide("code", "rapport.modele.code-invalide");
    if (RapportMemoire.estPeriodeInvalide(saisie)) return invalide("periode", "rapport.periode.invalide");
    if (this.modeles.some((modele) => modele.code === saisie.code)) return Promise.reject(new ErreurApi(409, "rapport.modele.code-existant"));
    this.modeles.push({ ...saisie, id: `modele-${String(this.modeles.length + 1)}`, version: 0 });
    return Promise.resolve();
  }

  modifierModele(id: string, saisie: SaisieModeleRapport, version: number): Promise<void> {
    const modele = this.modeles.find((candidat) => candidat.id === id);
    if (modele === undefined) return Promise.reject(new ErreurApi(404, "rapport.modele.introuvable"));
    if ((saisie.filtres["organismes"] ?? []).some((organisme) => !UUID.test(organisme))) {
      return invalide("organismes", "microbiologie.cumul.organisme-invalide");
    }
    if (modele.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI));
    if (RapportMemoire.estPeriodeInvalide(saisie)) return invalide("periode", "rapport.periode.invalide");
    this.modeles = this.modeles.map((candidat) => (candidat.id === id ? { ...candidat, ...saisie, code: modele.code, version: version + 1 }
      : candidat));
    return Promise.resolve();
  }

  private static estPeriodeInvalide(saisie: SaisieModeleRapport): boolean {
    const periode = saisie.periode;
    return "joursGlissants" in periode ? periode.joursGlissants < 1 || periode.joursGlissants > JOURS_MAXIMAUX : periode.au < periode.du;
  }

  modifierParAutrui(id: string): void {
    this.modeles = this.modeles.map((modele) => (modele.id === id ? { ...modele, version: modele.version + 1 } : modele));
  }

  executerModele(id: string): Promise<TableauRapport> {
    const modele = this.modeles.find((candidat) => candidat.id === id);
    if (modele === undefined) return Promise.reject(new ErreurApi(404, "rapport.modele.introuvable"));
    return Promise.resolve(this.tableaux[modele.type] ?? INTERVENTIONS);
  }

  exporterModele(id: string, format: FormatExport): Promise<FichierTelecharge> {
    const modele = this.modeles.find((candidat) => candidat.id === id);
    if (modele === undefined) return Promise.reject(new ErreurApi(404, "rapport.modele.introuvable"));
    this.exportsModele.push({ id, format });
    return Promise.resolve({ nom: `rapport-${modele.code.toLowerCase()}.${format}`, contenu: new Blob(["rapport"]) });
  }
}
