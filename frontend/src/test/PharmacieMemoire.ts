import { ErreurApi, type ConflitVersion } from "../commun/domaine/erreur/ErreursApi";
import { TAILLE_PAGE, decouper } from "../commun/domaine/regle/pagination";
import type { PharmacieGateway } from "../pharmacie/application/port/PharmacieGateway";
import type {
  Antimicrobien, ChangementSurveillance, Ddd, DddSaisie, DescriptionSaisie, DesignationPharmacie, NouvelAntimicrobien, PageDe,
  ParametresPharmacie,
} from "../pharmacie/domaine/modele/Antimicrobien";
import type { AdministrationPatient } from "../pharmacie/domaine/modele/Administration";
import type { Reprise, RepriseProposee, RepriseSaisie } from "../pharmacie/domaine/modele/Reprise";
import { lireQuantite } from "../pharmacie/domaine/regle/quantite";

const CODE = /^[A-Z0-9][A-Z0-9_.-]{0,39}$/;

/**
 * Catalogues de démonstration des tests : voies (IV, PO) et unités (G), désignés par défaut ; catalogue des médicaments de la
 * source proposé, non désigné (VM-04).
 */
export const PARAMETRES_DESIGNES: ParametresPharmacie = {
  catalogueVoiesId: "k-voies", catalogueUnitesId: "k-unites", catalogueMedicamentsId: null,
  catalogues: [{ id: "k-voies", code: "voie-administration", libelles: { "fr-CA": "Voies", "en-CA": "Routes" } },
    { id: "k-unites", code: "unite-dose", libelles: { "fr-CA": "Unités" } },
    { id: "k-medicaments", code: "medicament-source", libelles: { "fr-CA": "Médicaments de la source" } }],
  voies: [{ code: "IV", libelles: { "fr-CA": "Intraveineuse", "en-CA": "Intravenous" } }, { code: "PO", libelles: { "fr-CA": "Orale" } }],
  unites: [{ code: "G", libelles: { "fr-CA": "g" } }],
  version: 0,
};

const AUTRUI: ConflitVersion = { auteur: "Une autre personne", modifieLe: "2026-11-10T14:00:00Z" };

function refus(champ: string, code: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]));
}

function concurrente(auteur: ConflitVersion): Promise<never> {
  return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], auteur));
}

function libelles(description: DescriptionSaisie): Readonly<Record<string, string>> {
  return description.libelleAnglais.trim() === "" ? { "fr-CA": description.libelleFrancais }
    : { "fr-CA": description.libelleFrancais, "en-CA": description.libelleAnglais };
}

/** La DDD après une correction (quantité et unité saisies), sinon `null`. */
function dddCorrigee(saisie: RepriseSaisie): Ddd | null {
  return saisie.proposee.nature === "CORRECTION_DDD"
    ? { ...saisie.proposee.ddd, quantite: lireQuantite(saisie.quantite) ?? 0, unite: saisie.unite } : null;
}

/** L'antimicrobien réparé : retrait annulé (dernière période rouverte), DDD annulée (retirée) ou corrigée (remplacée). */
function reparer(antimicrobien: Antimicrobien, proposee: RepriseProposee, corrigee: Ddd | null): Antimicrobien {
  if (proposee.nature === "ANNULATION_RETRAIT") {
    return { ...antimicrobien, surveillances: antimicrobien.surveillances.map((periode, rang, toutes) =>
      (rang === toutes.length - 1 ? { ...periode, fin: null } : periode)) };
  }
  const remplacer = (ddd: Ddd) => (ddd === proposee.ddd ? corrigee : ddd);
  const garder = (ddd: Ddd | null): ddd is Ddd => ddd !== null;
  return { ...antimicrobien, historiqueDdd: antimicrobien.historiqueDdd.map(remplacer).filter(garder),
    dddEnVigueur: antimicrobien.dddEnVigueur.map(remplacer).filter(garder) };
}

function entreeJournal(saisie: RepriseSaisie, corrigee: Ddd | null): Reprise {
  const { proposee } = saisie;
  const estRetrait = proposee.nature === "ANNULATION_RETRAIT";
  return { nature: proposee.nature, voie: estRetrait ? null : proposee.ddd.voie, date: estRetrait ? "2026-01-01" : proposee.ddd.effetDu,
    avant: estRetrait ? null : proposee.ddd, apres: corrigee, finAvant: estRetrait ? proposee.fin : null, motif: saisie.motif,
    auteur: "Pharm. Rose Tremblay", le: "2026-12-02T15:00:00Z" };
}

/**
 * Doublure en mémoire du référentiel des antimicrobiens : mêmes refus que l'API pour les cas exercés par les écrans, dont le
 * verrou optimiste (ADR 0040) : chaque écriture avance la version de 1, une version dépassée est refusée en nommant l'auteur.
 */
export class PharmacieMemoire implements PharmacieGateway {
  antimicrobiens: Antimicrobien[];
  parametres: ParametresPharmacie;
  /** Auteur de la dernière écriture d'une autre session, nommé par le refus d'une version dépassée. */
  private auteurCourant: ConflitVersion = AUTRUI;
  private panneRelecture: Error | undefined;

  constructor(initiaux: readonly Antimicrobien[] = [], parametres: ParametresPharmacie = PARAMETRES_DESIGNES) {
    this.antimicrobiens = [...initiaux];
    this.parametres = parametres;
  }

  listerAntimicrobiens(page: number): Promise<PageDe<Antimicrobien>> {
    const tries = [...this.antimicrobiens].sort((a, b) => a.code.localeCompare(b.code));
    const { visibles, totalPages } = decouper(tries, page, TAILLE_PAGE);
    return Promise.resolve({ elements: visibles, page, totalPages });
  }

  lireAntimicrobien(id: string): Promise<Antimicrobien> {
    if (this.panneRelecture !== undefined) return Promise.reject(this.panneRelecture);
    const trouve = this.antimicrobiens.find((antimicrobien) => antimicrobien.id === id);
    return trouve === undefined ? Promise.reject(new ErreurApi(404, "pharmacie.antimicrobien.introuvable")) : Promise.resolve(trouve);
  }

  /** La relecture de la version courante échoue désormais (ex. session expirée entre-temps). */
  echouerRelecture(erreur: Error): void {
    this.panneRelecture = erreur;
  }

  /** L'autre session enregistre une nouvelle version de l'antimicrobien (EF-03). */
  modifierParAutrui(id: string, abreviation: string, auteur: ConflitVersion): void {
    this.auteurCourant = auteur;
    this.remplacer(id, (antimicrobien) => ({ ...antimicrobien, abreviation }));
  }

  /** L'autre session désigne d'autres catalogues (EF-03). */
  designerParAutrui(designation: DesignationPharmacie, auteur: ConflitVersion): void {
    this.auteurCourant = auteur;
    this.parametres = { ...this.parametres, ...designation, version: this.parametres.version + 1 };
  }

  creerAntimicrobien(nouvel: NouvelAntimicrobien): Promise<string> {
    if (!CODE.test(nouvel.code)) return refus("code", "pharmacie.antimicrobien.code-invalide");
    if (this.antimicrobiens.some((existant) => existant.code === nouvel.code)) {
      return Promise.reject(new ErreurApi(409, "pharmacie.antimicrobien.code-deja-utilise"));
    }
    const id = `a-${String(this.antimicrobiens.length + 1)}`;
    this.antimicrobiens.push({ id, code: nouvel.code, libelles: libelles(nouvel), abreviation: nouvel.abreviation,
      codeAtc: nouvel.codeAtc, classeAtc: nouvel.codeAtc.slice(0, 5), estSousSurveillance: false, dddEnVigueur: [], historiqueDdd: [],
      surveillances: [], version: 0 });
    return Promise.resolve(id);
  }

  modifierAntimicrobien(id: string, description: DescriptionSaisie, version: number): Promise<void> {
    if (description.abreviation === "") return refus("abreviation", "pharmacie.antimicrobien.abreviation-invalide");
    if (this.antimicrobiens.find((antimicrobien) => antimicrobien.id === id)?.version !== version) {
      return concurrente(this.auteurCourant);
    }
    this.remplacer(id, (antimicrobien) => ({ ...antimicrobien, libelles: libelles(description), abreviation: description.abreviation,
      codeAtc: description.codeAtc, classeAtc: description.codeAtc.slice(0, 5) }));
    return Promise.resolve();
  }

  definirDdd(id: string, saisie: DddSaisie): Promise<void> {
    const quantite = lireQuantite(saisie.quantite);
    if (quantite === null) return refus("quantite", "pharmacie.ddd.quantite-invalide");
    const ddd = { voie: saisie.voie, quantite, unite: saisie.unite, effetDu: saisie.effetDu };
    this.remplacer(id, (antimicrobien) => ({ ...antimicrobien, historiqueDdd: [...antimicrobien.historiqueDdd, ddd],
      dddEnVigueur: [...antimicrobien.dddEnVigueur.filter((autre) => autre.voie !== ddd.voie), ddd] }));
    return Promise.resolve();
  }

  changerSurveillance(id: string, changement: ChangementSurveillance, date: string): Promise<void> {
    if (date === "") return refus("effetDu", "commun.validation.requis");
    this.remplacer(id, (antimicrobien) => {
      const surveillances = changement === "placement" ? [...antimicrobien.surveillances, { debut: date, fin: null }]
        : antimicrobien.surveillances.map((periode) => (periode.fin === null ? { ...periode, fin: date } : periode));
      return { ...antimicrobien, estSousSurveillance: changement === "placement", surveillances };
    });
    return Promise.resolve();
  }

  /** Journal des reprises par antimicrobien, le plus récent d'abord (VM-01-R). */
  reprises: Record<string, Reprise[]> = {};

  /** Comme l'API : motif de 10 caractères au moins, version lue exigée ; l'historique est réparé, l'entrée inscrite au journal. */
  reprendre(id: string, saisie: RepriseSaisie, version: number): Promise<void> {
    if (saisie.motif.trim().length < 10) return refus("motif", "pharmacie.reprise.motif-invalide");
    if (this.antimicrobiens.find((antimicrobien) => antimicrobien.id === id)?.version !== version) {
      return concurrente(this.auteurCourant);
    }
    const corrigee = dddCorrigee(saisie);
    this.remplacer(id, (antimicrobien) => reparer(antimicrobien, saisie.proposee, corrigee));
    this.reprises[id] = [entreeJournal(saisie, corrigee), ...(this.reprises[id] ?? [])];
    return Promise.resolve();
  }

  /** Seule la lecture du journal des reprises échoue. */
  estJournalRepriseEnPanne = false;

  listerReprises(id: string, page: number): Promise<PageDe<Reprise>> {
    if (this.estJournalRepriseEnPanne) return Promise.reject(new ErreurApi(500, "commun.erreur-interne"));
    const { visibles, totalPages } = decouper(this.reprises[id] ?? [], page, TAILLE_PAGE);
    return Promise.resolve({ elements: visibles, page, totalPages });
  }

  lireParametres(): Promise<ParametresPharmacie> {
    return Promise.resolve(this.parametres);
  }

  designerParametres(designation: DesignationPharmacie, version: number): Promise<void> {
    if (this.parametres.version !== version) return concurrente(this.auteurCourant);
    this.parametres = { ...this.parametres, ...designation, version: version + 1 };
    return Promise.resolve();
  }

  /** Désignation au référentiel : sans version (ADR 0042) ; un catalogue inconnu du tenant est introuvable, comme pour l'API. */
  designerCatalogueMedicaments(catalogueId: string | null): Promise<void> {
    if (catalogueId !== null && !this.parametres.catalogues.some((catalogue) => catalogue.id === catalogueId)) {
      return Promise.reject(new ErreurApi(404, "referentiel.catalogue.introuvable"));
    }
    this.parametres = { ...this.parametres, catalogueMedicamentsId: catalogueId };
    return Promise.resolve();
  }

  /** Administrations par usager (VM-04) ; un usager absent est introuvable (404), comme un usager d'un autre tenant pour l'API. */
  administrations: Readonly<Record<string, readonly AdministrationPatient[]>> = {};

  listerAdministrations(patient: string, page: number): Promise<PageDe<AdministrationPatient>> {
    const administrations = this.administrations[patient];
    if (administrations === undefined) return Promise.reject(new ErreurApi(404, "pharmacie.patient.introuvable"));
    const triees = [...administrations].sort((a, b) => b.administreeLe.localeCompare(a.administreeLe) || b.id.localeCompare(a.id));
    const { visibles, totalPages } = decouper(triees, page, TAILLE_PAGE);
    return Promise.resolve({ elements: visibles, page, totalPages });
  }

  private remplacer(id: string, transformation: (antimicrobien: Antimicrobien) => Antimicrobien): void {
    this.antimicrobiens = this.antimicrobiens.map((antimicrobien) => (antimicrobien.id === id
      ? { ...transformation(antimicrobien), version: antimicrobien.version + 1 } : antimicrobien));
  }
}
