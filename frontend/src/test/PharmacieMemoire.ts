import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import { TAILLE_PAGE, decouper } from "../commun/domaine/regle/pagination";
import type { PharmacieGateway } from "../pharmacie/application/port/PharmacieGateway";
import type {
  Antimicrobien, ChangementSurveillance, DddSaisie, DescriptionSaisie, NouvelAntimicrobien, PageDe,
} from "../pharmacie/domaine/modele/Antimicrobien";
import { lireQuantite } from "../pharmacie/domaine/regle/quantite";

const CODE = /^[A-Z0-9][A-Z0-9_.-]{0,39}$/;

function refus(champ: string, code: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]));
}

function libelles(description: DescriptionSaisie): Readonly<Record<string, string>> {
  return description.libelleAnglais.trim() === "" ? { "fr-CA": description.libelleFrancais }
    : { "fr-CA": description.libelleFrancais, "en-CA": description.libelleAnglais };
}

/** Doublure en mémoire du référentiel des antimicrobiens : mêmes refus que l'API pour les cas exercés par les écrans. */
export class PharmacieMemoire implements PharmacieGateway {
  antimicrobiens: Antimicrobien[];

  constructor(initiaux: readonly Antimicrobien[] = []) {
    this.antimicrobiens = [...initiaux];
  }

  listerAntimicrobiens(page: number): Promise<PageDe<Antimicrobien>> {
    const tries = [...this.antimicrobiens].sort((a, b) => a.code.localeCompare(b.code));
    const { visibles, totalPages } = decouper(tries, page, TAILLE_PAGE);
    return Promise.resolve({ elements: visibles, page, totalPages });
  }

  creerAntimicrobien(nouvel: NouvelAntimicrobien): Promise<string> {
    if (!CODE.test(nouvel.code)) return refus("code", "pharmacie.antimicrobien.code-invalide");
    if (this.antimicrobiens.some((existant) => existant.code === nouvel.code)) {
      return Promise.reject(new ErreurApi(409, "pharmacie.antimicrobien.code-deja-utilise"));
    }
    const id = `a-${String(this.antimicrobiens.length + 1)}`;
    this.antimicrobiens.push({ id, code: nouvel.code, libelles: libelles(nouvel), abreviation: nouvel.abreviation,
      codeAtc: nouvel.codeAtc, classeAtc: nouvel.codeAtc.slice(0, 5), estSousSurveillance: false, dddEnVigueur: [], historiqueDdd: [],
      surveillances: [] });
    return Promise.resolve(id);
  }

  modifierAntimicrobien(id: string, description: DescriptionSaisie): Promise<void> {
    if (description.abreviation === "") return refus("abreviation", "pharmacie.antimicrobien.abreviation-invalide");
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

  private remplacer(id: string, transformation: (antimicrobien: Antimicrobien) => Antimicrobien): void {
    this.antimicrobiens = this.antimicrobiens.map((antimicrobien) => (antimicrobien.id === id ? transformation(antimicrobien) : antimicrobien));
  }
}
