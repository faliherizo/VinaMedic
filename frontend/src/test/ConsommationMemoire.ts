import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import { TAILLE_PAGE } from "../commun/domaine/regle/pagination";
import type { ConsommationGateway } from "../consommation/application/port/ConsommationGateway";
import type { AntibiotiquesInfection, FenetreInfection } from "../consommation/domaine/modele/AntibiotiquesInfection";
import type {
  Consommation, DimensionsConsommation, FiltresConsommation, IndicateursConsommation, LigneConsommation, NonCalculable,
} from "../consommation/domaine/modele/Consommation";
import { erreursDesFiltres } from "../consommation/domaine/regle/filtres";
import { dateIso } from "../consommation/domaine/regle/periode";

/** Population servie par la doublure, quels que soient les filtres : jours-présence, total, toutes les lignes, non calculables. */
export interface ResultatMemoire {
  readonly joursPresence: number;
  readonly total: IndicateursConsommation;
  readonly lignes: readonly LigneConsommation[];
  readonly nonCalculables: readonly NonCalculable[];
}

export const INDICATEURS_NULS: IndicateursConsommation = { ddd: 0, dot: 0, lot: 0, dddPour1000: null, dotPour1000: null, lotPour1000: null,
  administrations: 0, administrationsSansDdd: 0 };

const AUCUNE_CONSOMMATION: ResultatMemoire = { joursPresence: 0, total: INDICATEURS_NULS, lignes: [], nonCalculables: [] };
const AUCUNE_DIMENSION: DimensionsConsommation = { installations: [], molecules: [], classesAtc: [], voies: [] };

function refus(champ: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code: "commun.validation.invalide" }]));
}

function decaler(date: string, jours: number): string {
  const jour = new Date(`${date}T12:00:00`);
  jour.setDate(jour.getDate() + jours);
  return dateIso(jour);
}

/**
 * Doublure en mémoire, mêmes refus que l'API : filtres invalides (400 nommant le filtre), fenêtre hors bornes (400 nommant la
 * durée), usager de `patientsInconnus` (404). Les lignes sont paginées par dix ; un usager sans antibiotiques configurés reçoit
 * deux fenêtres vides, bornées comme l'API les borne.
 */
export class ConsommationMemoire implements ConsommationGateway {
  readonly calculs: FiltresConsommation[] = [];
  readonly lectures: { patient: string; fenetre: FenetreInfection }[] = [];
  readonly patientsInconnus = new Set<string>();

  constructor(
    private readonly resultat: ResultatMemoire = AUCUNE_CONSOMMATION,
    private readonly dimensions: DimensionsConsommation = AUCUNE_DIMENSION,
    private readonly antibiotiques: Readonly<Record<string, AntibiotiquesInfection>> = {},
  ) {}

  calculer(filtres: FiltresConsommation): Promise<Consommation> {
    this.calculs.push(filtres);
    const erreur = erreursDesFiltres(filtres)[0];
    if (erreur !== undefined) return refus(erreur.champ);
    const { lignes } = this.resultat;
    return Promise.resolve({ du: filtres.du, au: filtres.au, regrouperPar: filtres.regrouperPar, joursPresence: this.resultat.joursPresence,
      total: this.resultat.total, nonCalculables: this.resultat.nonCalculables,
      lignes: { elements: lignes.slice((filtres.page - 1) * TAILLE_PAGE, filtres.page * TAILLE_PAGE), page: filtres.page,
        totalPages: Math.ceil(lignes.length / TAILLE_PAGE), total: lignes.length } });
  }

  lireDimensions(): Promise<DimensionsConsommation> {
    return Promise.resolve(this.dimensions);
  }

  lireAntibiotiquesInfection(patient: string, fenetre: FenetreInfection): Promise<AntibiotiquesInfection> {
    this.lectures.push({ patient, fenetre });
    if (fenetre.joursAvant < 1 || fenetre.joursAvant > 365) return refus("joursAvant");
    if (fenetre.joursPendant < 1 || fenetre.joursPendant > 365) return refus("joursPendant");
    if (this.patientsInconnus.has(patient)) return Promise.reject(new ErreurApi(404, "consommation.patient.introuvable"));
    const { episodeLe, joursAvant, joursPendant } = fenetre;
    return Promise.resolve(this.antibiotiques[patient] ?? { ...fenetre,
      avant: { du: decaler(episodeLe, -joursAvant), au: decaler(episodeLe, -1), lot: 0, molecules: [] },
      pendant: { du: episodeLe, au: decaler(episodeLe, joursPendant - 1), lot: 0, molecules: [] } } satisfies AntibiotiquesInfection);
  }
}
