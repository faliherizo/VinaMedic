import type { ListesTravailGateway, ModificationEntree } from "../suivi/application/port/ListesTravailGateway";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import { decouper, TAILLE_PAGE } from "../commun/domaine/regle/pagination";
import type {
  CriteresListe, Destinataire, EntreeListe, ListeTravail, NouvelleListe, OptionsListes, PageDe, SuiviUsager, UsagerListe,
  ValeursFiltresListe,
} from "../suivi/domaine/modele/ListesTravail";

const AUTEUR_CONCURRENT = { auteur: "Marie Gagnon", modifieLe: "2026-11-27T14:30:00Z" };

function page<T>(elements: readonly T[], numero: number): PageDe<T> {
  const decoupe = decouper(elements, numero, TAILLE_PAGE);
  return { elements: decoupe.visibles, page: decoupe.page, totalPages: decoupe.totalPages, total: elements.length };
}

/** « Ou » dans un filtre, un filtre vide ne restreignant rien ; un usager sans séjour n'a aucune valeur à retenir (VM-26). */
function retient(valeurs: readonly string[], recu: string | undefined): boolean {
  return valeurs.length === 0 || (recu !== undefined && valeurs.includes(recu));
}

function retientSejour(criteres: CriteresListe, sejour: UsagerListe["sejour"]): boolean {
  return retient(criteres.medecins, sejour?.medecin?.code) && retient(criteres.motifs, sejour?.motif?.code)
    && retient(criteres.specialites, sejour?.specialite?.code);
}

function conflit(): ErreurApi {
  return new ErreurApi(409, "commun.conflit.modification-concurrente", [], AUTEUR_CONCURRENT);
}

/**
 * Doublure en mémoire des listes de travail : mêmes refus que l'API (nom vide → 400 nommant `nom`, nom pris → 409, version dépassée →
 * 409 nommant l'auteur, usager déjà inscrit → 409, destinataire identique → 422). Les usagers d'une liste sont donnés par l'essai ;
 * un retrait les écarte, une annotation les modifie. Les appels sont mémorisés.
 */
export class ListesTravailMemoire implements ListesTravailGateway {
  readonly appels: string[] = [];
  readonly exports: CriteresListe[] = [];
  readonly listes: ListeTravail[];
  readonly usagers: Record<string, UsagerListe[]>;
  readonly suivis: Record<string, SuiviUsager> = {};
  options: OptionsListes = { unites: [], specialites: [] };
  destinataires: readonly Destinataire[] = [];

  constructor(listes: readonly ListeTravail[] = [], usagers: Readonly<Record<string, readonly UsagerListe[]>> = {}) {
    this.listes = [...listes];
    this.usagers = Object.fromEntries(Object.entries(usagers).map(([cle, valeur]) => [cle, [...valeur]]));
  }

  listerListes(numero: number): Promise<PageDe<ListeTravail>> {
    return Promise.resolve(page(this.listes, numero));
  }

  lireListe(id: string): Promise<ListeTravail> {
    const liste = this.listes.find((candidate) => candidate.id === id);
    return liste === undefined ? Promise.reject(new ErreurApi(404, "suivi.liste-travail-introuvable")) : Promise.resolve(liste);
  }

  lireOptions(): Promise<OptionsListes> {
    return Promise.resolve(this.options);
  }

  creerListe(nouvelle: NouvelleListe): Promise<ListeTravail> {
    if (nouvelle.nom.trim() === "") {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "nom", code: "commun.validation.requis" }]));
    }
    if (this.listes.some((liste) => liste.nom === nouvelle.nom.trim())) {
      return Promise.reject(new ErreurApi(409, "suivi.liste-travail.nom-deja-utilise"));
    }
    const liste: ListeTravail = { id: `l-${String(this.listes.length + 1)}`, nom: nouvelle.nom.trim(), nature: nouvelle.nature,
      uniteId: nouvelle.nature === "UNITE" ? nouvelle.uniteId : null,
      specialiteCode: nouvelle.nature === "SPECIALITE" ? nouvelle.specialiteCode : null, version: 0 };
    this.listes.push(liste);
    return Promise.resolve(liste);
  }

  renommerListe(id: string, nom: string, version: number): Promise<void> {
    const rang = this.listes.findIndex((liste) => liste.id === id);
    if (this.listes[rang]?.version !== version) return Promise.reject(conflit());
    this.listes[rang] = { ...this.listes[rang], nom, version: version + 1 };
    return Promise.resolve();
  }

  consulterUsagers(liste: string, criteres: CriteresListe, numero: number): Promise<PageDe<UsagerListe>> {
    this.appels.push(`usagers ${liste} ${criteres.tri} ${criteres.ordre} ${String(criteres.enAlerte)} ${String(numero)}`);
    const membres = (this.usagers[liste] ?? []).filter((usager) => (!criteres.enAlerte || usager.alertes.ouvertes > 0)
      && retientSejour(criteres, usager.sejour));
    return Promise.resolve(page(membres, numero));
  }

  exporter(liste: string, criteres: CriteresListe): Promise<FichierTelecharge> {
    this.exports.push(criteres);
    return Promise.resolve({ nom: `liste-${liste}.xlsx`, contenu: new Blob(["xlsx"]) });
  }

  /** Comme l'API : valeurs portées par les usagers de la liste, sans doublon, triées par code. */
  lireValeursFiltres(liste: string): Promise<ValeursFiltresListe> {
    const sejours = (this.usagers[liste] ?? []).flatMap((usager) => (usager.sejour === null ? [] : [usager.sejour]));
    const distincts = <T extends { readonly code: string }>(valeurs: readonly (T | null)[]): readonly T[] => [...new Map(valeurs
      .filter((valeur): valeur is T => valeur !== null).map((valeur) => [valeur.code, valeur])).values()]
      .sort((a, b) => a.code.localeCompare(b.code));
    return Promise.resolve({ medecins: distincts(sejours.map((sejour) => sejour.medecin)), motifs: distincts(sejours.map((sejour) => sejour.motif)),
      specialites: distincts(sejours.map((sejour) => sejour.specialite)) });
  }

  inscrireUsager(liste: string, patient: string, modification: ModificationEntree): Promise<EntreeListe> {
    this.appels.push(`inscrire ${liste} ${patient} ${String(modification.estRetire)}`);
    const membres = this.usagers[liste] ?? [];
    const present = membres.find((usager) => usager.patientId === patient);
    if (present?.entree != null) return Promise.reject(new ErreurApi(409, "suivi.liste-travail.usager-deja-inscrit"));
    this.appliquer(liste, patient, modification, 0);
    return Promise.resolve({ patientId: patient, estRetire: modification.estRetire, annotation: modification.annotation, version: 0 });
  }

  modifierUsager(liste: string, patient: string, modification: ModificationEntree, version: number): Promise<void> {
    this.appels.push(`modifier ${liste} ${patient} ${String(version)}`);
    const present = (this.usagers[liste] ?? []).find((usager) => usager.patientId === patient);
    if (present?.entree?.version !== version) return Promise.reject(conflit());
    this.appliquer(liste, patient, modification, version + 1);
    return Promise.resolve();
  }

  lireSuivi(patient: string): Promise<SuiviUsager> {
    return Promise.resolve(this.suivis[patient] ?? { estSuivi: false, responsable: null, estMoi: false, depuis: null, version: null });
  }

  prendreEnCharge(patient: string, destinataire: string | null): Promise<void> {
    this.appels.push(`prendre ${patient} ${destinataire ?? "moi"}`);
    if (this.suivis[patient]?.estSuivi === true) return Promise.reject(new ErreurApi(409, "suivi.suivi.deja-pris-en-charge"));
    const nom = destinataire === null ? "Moi" : this.nom(destinataire);
    this.suivis[patient] = { estSuivi: true, responsable: nom, estMoi: destinataire === null, depuis: "2026-11-28T09:00:00Z", version: 0 };
    return Promise.resolve();
  }

  transferer(patient: string, destinataire: string, version: number): Promise<void> {
    this.appels.push(`transferer ${patient} ${destinataire} ${String(version)}`);
    const courant = this.suivis[patient];
    if (courant?.version !== version) return Promise.reject(conflit());
    if (courant.responsable === this.nom(destinataire)) return Promise.reject(new ErreurApi(422, "suivi.suivi.destinataire-identique"));
    this.suivis[patient] = { ...courant, responsable: this.nom(destinataire), estMoi: false, version: version + 1 };
    return Promise.resolve();
  }

  listerDestinataires(numero: number): Promise<PageDe<Destinataire>> {
    return Promise.resolve(page(this.destinataires, numero));
  }

  private nom(destinataire: string): string {
    return this.destinataires.find((personne) => personne.id === destinataire)?.nom ?? destinataire;
  }

  private appliquer(liste: string, patient: string, modification: ModificationEntree, version: number): void {
    const membres = this.usagers[liste] ?? [];
    const autres = membres.filter((usager) => usager.patientId !== patient);
    const present = membres.find((usager) => usager.patientId === patient);
    const entree = { version, annotation: modification.annotation.trim() === "" ? null : modification.annotation.trim(),
      modifieeLe: "2026-11-28T09:00:00Z" };
    const base: UsagerListe = present ?? { patientId: patient, origine: "AJOUTE", entree: null, sejour: null,
      alertes: { ouvertes: 0, nouvellesDuJour: 0, prioriteCode: null, prioriteRang: null }, suivi: null };
    this.usagers[liste] = modification.estRetire ? autres : [...autres, { ...base, entree }];
  }
}
