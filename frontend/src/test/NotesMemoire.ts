import type { NotesGateway } from "../intervention/application/port/NotesGateway";
import { STRATEGIES_DEPOT, type Depot, type ParametresDepot, type SaisieDepot, type StatutDepot, type StrategieDepot }
  from "../intervention/domaine/modele/Depot";
import type { PageDe, ValeurProposee } from "../intervention/domaine/modele/Intervention";
import { demandeDepot } from "../intervention/domaine/regle/depots";
import { STRATEGIES_SIGNATURE, type ParametresSignature } from "../intervention/domaine/modele/Signature";
import type { ModeleNote, Note, NoteResume, SaisieModeleNote, TypeIdentifiantNote, VerificationNote } from "../intervention/domaine/modele/Note";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import { ErreurApi, type ConflitVersion } from "../commun/domaine/erreur/ErreursApi";

const AUTRUI: ConflitVersion = { auteur: "Pharm. Bruno Gagnon", modifieLe: "2026-11-28T14:00:00Z" };
const VARIABLE = /\{\{([^{}]*)\}\}/g;
const VARIABLES = new Set(["type", "recommandation", "resultat", "date"]);
export const MOT_DE_PASSE = "Hopital-2026";

function invalide(champ: string, code: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]));
}

/**
 * Doublure des notes (VM-13) : mêmes règles observables que l'API — variable inconnue refusée sur `corps`, version dépassée (409
 * nommant l'auteur), mot de passe faux (403), note signée qui redevient brouillon à la modification, PDF rendu.
 */
export class NotesMemoire implements NotesGateway {
  modeles: ModeleNote[];
  notes: Note[];
  typesIdentifiant: TypeIdentifiantNote[] = [{ id: "type-nam", code: "NAM", libelles: { "fr-CA": "Assurance maladie" } }];
  typeAssuranceMaladie: string | null = null;
  typesDocuments: ValeurProposee[] = [{ code: "NOTE-ATB", libelles: { "fr-CA": "Note d'antibiogouvernance", "en-CA": "Stewardship note" },
    estEnVigueur: true }, { code: "ANCIEN", libelles: { "fr-CA": "Ancienne note" }, estEnVigueur: false }];
  parametresDepot: ParametresDepot = { strategie: "AUCUN", destination: null };
  parametresSignature: ParametresSignature = { strategie: "PLATEFORME", certificat: null, vinaSign: null };
  estSignatureEnPanne = false;
  depots: Depot[] = [];
  /** Seule la lecture des dépôts échoue. */
  estDepotsEnPanne = false;
  /** Seule la liste des types de document échoue. */
  estTypesDocumentsEnPanne = false;
  /** La vérification constatera une altération du contenu signé. */
  estAlteree = false;
  estEnPanne = false;
  /** Seule la vérification échoue (serveur indisponible). */
  estVerificationEnPanne = false;
  /** Seul le PDF échoue (ex. consignation refusée). */
  estPdfEnPanne = false;
  telechargements: string[] = [];

  constructor(modeles: readonly ModeleNote[] = [], notes: readonly Note[] = []) {
    this.modeles = [...modeles];
    this.notes = [...notes];
  }

  modifierParAutrui(id: string): void {
    this.notes = this.notes.map((note) => (note.id === id ? { ...note, version: note.version + 1 } : note));
  }

  listerModeles(): Promise<readonly ModeleNote[]> {
    return this.estEnPanne ? Promise.reject(new ErreurApi(500, "commun.erreur-interne")) : Promise.resolve(this.modeles);
  }

  lireParametresDepot(): Promise<ParametresDepot> {
    return Promise.resolve(this.parametresDepot);
  }

  /** Mêmes refus que l'API : stratégie inconnue, HL7 sans hôte ou sans port (400 nommant le champ). */
  definirDepot(saisie: SaisieDepot): Promise<void> {
    const demande = demandeDepot(saisie);
    if (!STRATEGIES_DEPOT.some((strategie) => strategie === demande.strategie)) return invalide("strategieDepot", "intervention.depot.strategie-inconnue");
    if (demande.strategie === "HL7_MDM" && (demande.hote === null || demande.port === null)) {
      return invalide("destinationDepot", "intervention.depot.destination-requise");
    }
    this.parametresDepot = { strategie: demande.strategie as StrategieDepot, destination: demande.hote === null || demande.port === null ? null
      : { hote: demande.hote, port: demande.port, estTls: demande.estTls } };
    return Promise.resolve();
  }

  listerDepots(page: number, statut: StatutDepot | null): Promise<PageDe<Depot>> {
    if (this.estDepotsEnPanne) return Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
    const retenus = this.depots.filter((depot) => statut === null || depot.statut === statut);
    return Promise.resolve({ elements: retenus.slice((page - 1) * 20, page * 20), page, total: retenus.length,
      totalPages: Math.max(1, Math.ceil(retenus.length / 20)) });
  }

  depotsDeNote(id: string): Promise<readonly Depot[]> {
    return this.estDepotsEnPanne ? Promise.reject(new ErreurApi(500, "commun.erreur-interne"))
      : Promise.resolve(this.depots.filter((depot) => depot.noteId === id));
  }

  lireParametresSignature(): Promise<ParametresSignature> {
    return this.estSignatureEnPanne ? Promise.reject(new ErreurApi(500, "commun.erreur-interne")) : Promise.resolve(this.parametresSignature);
  }

  definirSignature(strategie: string): Promise<void> {
    const choisie = STRATEGIES_SIGNATURE.find((candidate) => candidate === strategie);
    if (choisie === undefined) return invalide("strategieSignature", "intervention.signature.strategie-inconnue");
    if (choisie === "ETABLISSEMENT" && this.parametresSignature.certificat === null) {
      return Promise.reject(new ErreurApi(409, "intervention.note.certificat-invalide"));
    }
    if (choisie === "VINASIGN" && this.parametresSignature.vinaSign === null) {
      return Promise.reject(new ErreurApi(409, "intervention.signature.vinasign-non-configure"));
    }
    this.parametresSignature = { ...this.parametresSignature, strategie: choisie };
    return Promise.resolve();
  }

  rejouerDepot(id: string): Promise<void> {
    const depot = this.depots.find((candidat) => candidat.id === id);
    if (depot === undefined) return Promise.reject(new ErreurApi(404, "intervention.depot.introuvable"));
    if (depot.statut !== "ECHEC") return Promise.reject(new ErreurApi(409, "intervention.depot.non-rejouable"));
    this.depots = this.depots.map((candidat) => (candidat.id === id ? { ...candidat, statut: "EN_ATTENTE", tentatives: 0, motif: null }
      : candidat));
    return Promise.resolve();
  }

  listerTypesDocuments(): Promise<readonly ValeurProposee[]> {
    return this.estTypesDocumentsEnPanne ? Promise.reject(new ErreurApi(500, "commun.erreur-interne")) : Promise.resolve(this.typesDocuments);
  }

  creerModele(saisie: SaisieModeleNote): Promise<void> {
    const erreur = NotesMemoire.erreurDeSaisie(saisie);
    if (erreur !== null) return erreur;
    if (this.modeles.some((modele) => modele.code === saisie.code)) return Promise.reject(new ErreurApi(409, "intervention.modele.code-existant"));
    this.modeles.push({ ...saisie, id: `modele-${String(this.modeles.length + 1)}`, version: 0 });
    return Promise.resolve();
  }

  modifierModele(id: string, saisie: SaisieModeleNote, version: number): Promise<void> {
    const modele = this.modeles.find((candidat) => candidat.id === id);
    if (modele === undefined) return Promise.reject(new ErreurApi(404, "intervention.modele.introuvable"));
    if (modele.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI));
    const erreur = NotesMemoire.erreurDeSaisie(saisie);
    if (erreur !== null) return erreur;
    this.modeles = this.modeles.map((candidat) => (candidat.id === id ? { ...candidat, ...saisie, code: modele.code, version: version + 1 } : candidat));
    return Promise.resolve();
  }

  listerTypesIdentifiant(): Promise<readonly TypeIdentifiantNote[]> {
    return Promise.resolve(this.typesIdentifiant);
  }

  lireTypeAssuranceMaladie(): Promise<string | null> {
    return Promise.resolve(this.typeAssuranceMaladie);
  }

  designerTypeAssuranceMaladie(type: string | null): Promise<void> {
    this.typeAssuranceMaladie = type;
    return Promise.resolve();
  }

  listerNotes(intervention: string): Promise<readonly NoteResume[]> {
    if (this.estEnPanne) return Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
    return Promise.resolve(this.notes.filter((note) => note.interventionId === intervention).map((note) => ({ id: note.id, modeleId: "modele-1",
      typeDocument: note.typeDocument, etat: note.etat, versionCourante: note.versions.length,
      modifieeLe: note.versions[note.versions.length - 1]?.le ?? "", version: note.version })));
  }

  generer(intervention: string, modele: string): Promise<void> {
    const choisi = this.modeles.find((candidat) => candidat.id === modele);
    if (choisi === undefined) return invalide("modeleId", "intervention.note.modele-inconnu");
    if (!choisi.estActif) return Promise.reject(new ErreurApi(422, "intervention.modele.inactif"));
    this.notes.push({ id: `note-${String(this.notes.length + 1)}`, interventionId: intervention, typeDocument: choisi.typeDocument, etat: "BROUILLON",
      versions: [{ no: 1, contenu: choisi.corps.replaceAll(VARIABLE, ""), par: "Pharm. Léa Roy", le: "2026-11-30T15:00:00Z" }],
      signatures: [], version: 0 });
    return Promise.resolve();
  }

  lireNote(id: string): Promise<Note> {
    const note = this.notes.find((candidate) => candidate.id === id);
    return note === undefined ? Promise.reject(new ErreurApi(404, "intervention.note.introuvable")) : Promise.resolve(note);
  }

  modifier(id: string, contenu: string, version: number): Promise<void> {
    const note = this.notes.find((candidate) => candidate.id === id);
    if (note === undefined) return Promise.reject(new ErreurApi(404, "intervention.note.introuvable"));
    if (note.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI));
    if (contenu.trim() === "") return invalide("contenu", "intervention.note.contenu-invalide");
    this.remplacer({ ...note, etat: "BROUILLON", version: version + 1,
      versions: [...note.versions, { no: note.versions.length + 1, contenu, par: "Pharm. Léa Roy", le: "2026-11-30T16:00:00Z" }] });
    return Promise.resolve();
  }

  signer(id: string, motDePasse: string, version: number): Promise<void> {
    const note = this.notes.find((candidate) => candidate.id === id);
    if (note === undefined) return Promise.reject(new ErreurApi(404, "intervention.note.introuvable"));
    if (note.version !== version) return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTRUI));
    if (motDePasse !== MOT_DE_PASSE) return Promise.reject(new ErreurApi(403, "intervention.note.signature-refusee"));
    this.remplacer({ ...note, etat: "SIGNEE", version: version + 1, signatures: [...note.signatures,
      { version: note.versions.length, signataire: "Pharm. Léa Roy", le: "2026-11-30T17:00:00Z", empreinte: "a".repeat(64) }] });
    return Promise.resolve();
  }

  verifier(id: string): Promise<VerificationNote> {
    if (this.estVerificationEnPanne) return Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
    const signature = this.notes.find((candidate) => candidate.id === id)?.signatures.at(-1) ?? null;
    if (signature === null) return Promise.resolve({ statut: "NON_SIGNEE", signature: null });
    return Promise.resolve({ statut: this.estAlteree ? "ALTEREE" : "INTACTE", signature });
  }

  telechargerPdf(id: string): Promise<FichierTelecharge> {
    if (this.estPdfEnPanne) return Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
    this.telechargements.push(id);
    return Promise.resolve({ nom: `note-${id}.pdf`, contenu: new Blob(["%PDF-1.7"], { type: "application/pdf" }) });
  }

  private remplacer(note: Note): void {
    this.notes = this.notes.map((courante) => (courante.id === note.id ? note : courante));
  }

  private static erreurDeSaisie(saisie: SaisieModeleNote): Promise<never> | null {
    const inconnues = [...saisie.corps.matchAll(VARIABLE)].map((trouvee) => trouvee[1] ?? "").filter((nom) => !VARIABLES.has(nom));
    if (inconnues.length > 0) return invalide("corps", "intervention.modele.variable-inconnue");
    return (saisie.libelles["fr-CA"] ?? "").trim() === "" ? invalide("libelleFr", "intervention.modele.libelles-invalides") : null;
  }
}
