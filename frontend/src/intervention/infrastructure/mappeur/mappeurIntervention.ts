import { enRequete } from "../../../commun/domaine/regle/parametresUrl";
import { versLieuUsager } from "../../../commun/infrastructure/mappeur/mappeurLieuUsager";
import type {
  AlerteATraiter, CataloguesIntervention, CorrectionSaisie, EntreeHistorique, FiltresInterventions, Intervention,
  InterventionDetaillee, NouvelleIntervention, PageDe, SuiviSaisi, UniteFiltre, ValeurIntervention, ValeurProposee,
} from "../../domaine/modele/Intervention";
import { parametresDesFiltresInterventions } from "../../domaine/regle/interventions";
import type {
  AlerteATraiterDto, CataloguesInterventionDto, EntreeInterventionDto, InterventionDto, InterventionResumeDto,
  OptionsFiltresInterventionsDto, PageInterventionsDto, ValeurInterventionDto, ValeurProposeeDto,
} from "../dto/InterventionDto";

function versValeur(dto: ValeurInterventionDto | null | undefined): ValeurIntervention | null {
  return dto == null ? null : { code: dto.code, libelles: dto.libelles };
}

export function versIntervention(dto: InterventionResumeDto): Intervention {
  return { id: dto.id, patientId: dto.patientId, alerteId: dto.alerteId ?? null, du: dto.du, type: { code: dto.type.code,
    libelles: dto.type.libelles }, resultat: versValeur(dto.resultat), recommandation: dto.recommandation,
  consigneeLe: dto.consigneeLe, consigneePar: dto.consigneePar ?? null, dernierSuiviDu: dto.dernierSuiviDu ?? null, entrees: dto.entrees,
  version: dto.version, lieu: versLieuUsager(dto.lieu) };
}

function versEntree(dto: EntreeInterventionDto): EntreeHistorique {
  return { rang: dto.rang, nature: dto.nature, datee: dto.datee, le: dto.le, par: dto.par ?? null, type: versValeur(dto.type),
    resultat: versValeur(dto.resultat), texte: dto.texte ?? null, motif: dto.motif ?? null };
}

export function versInterventionDetaillee(dto: InterventionDto): InterventionDetaillee {
  return { ...versIntervention(dto), historique: dto.historique.map(versEntree) };
}

export function versPage(dto: PageInterventionsDto): PageDe<Intervention> {
  return { elements: dto.elements.map(versIntervention), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}

/** Valeur proposée d'un catalogue désigné (type, résultat, type de document), en vigueur ou non. */
export function versValeurProposee(valeur: ValeurProposeeDto): ValeurProposee {
  return { code: valeur.code, libelles: valeur.libelles, estEnVigueur: valeur.estEnVigueur };
}

export function versCatalogues(dto: CataloguesInterventionDto): CataloguesIntervention {
  return { types: dto.types.map(versValeurProposee), resultats: dto.resultats.map(versValeurProposee) };
}

export function versAlerte(dto: AlerteATraiterDto): AlerteATraiter {
  return { id: dto.id, patientId: dto.patientId, regle: { code: dto.regle.code, libelles: dto.regle.libelles },
    motif: { code: dto.motif.code, arguments: dto.motif.arguments }, version: dto.version };
}

/** Une saisie vide est envoyée nulle : le serveur nomme le champ obligatoire, ou n'y voit aucune valeur facultative. */
function ouNul(valeur: string): string | null {
  const nette = valeur.trim();
  return nette === "" ? null : nette;
}

export function versDemandeConsignation(nouvelle: NouvelleIntervention): Readonly<Record<string, string | null>> {
  return { patientId: nouvelle.patientId, alerteId: nouvelle.alerte?.id ?? null, type: ouNul(nouvelle.type),
    recommandation: ouNul(nouvelle.recommandation), resultat: ouNul(nouvelle.resultat) };
}

export function versDemandeSuivi(suivi: SuiviSaisi): Readonly<Record<string, string | null>> {
  return { date: ouNul(suivi.date), commentaire: ouNul(suivi.commentaire), resultat: ouNul(suivi.resultat) };
}

export function versDemandeCorrection(correction: CorrectionSaisie): Readonly<Record<string, string | null>> {
  return { motif: ouNul(correction.motif), type: ouNul(correction.type), resultat: ouNul(correction.resultat),
    recommandation: ouNul(correction.recommandation) };
}

/** Paramètres de requête de la liste : ceux de l'adresse de l'écran (filtres posés), puis la page et sa taille. */
export function versRequeteInterventions(filtres: FiltresInterventions, page: number, taille: number): string {
  return enRequete([...parametresDesFiltresInterventions(filtres), ["page", String(page)], ["taille", String(taille)]]);
}

export function versUnitesFiltre(dto: OptionsFiltresInterventionsDto): readonly UniteFiltre[] {
  return dto.unites.map((unite) => ({ id: unite.id, nom: unite.nom, installationNom: unite.installationNom }));
}
