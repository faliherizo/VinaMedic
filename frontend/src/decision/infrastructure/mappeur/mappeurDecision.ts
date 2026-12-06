import { enRequete } from "../../../commun/domaine/regle/parametresUrl";
import { versLieuUsager } from "../../../commun/infrastructure/mappeur/mappeurLieuUsager";
import type {
  Alerte, ContenuSaisi, FiltresAlertes, OptionsFiltresAlertes, PageDe, Priorite, RegleDepistage, Strategie, VersionRegle,
} from "../../domaine/modele/Decision";
import { parametresDesFiltresAlertes } from "../../domaine/regle/alertes";
import type {
  AlerteDto, OptionsFiltresAlertesDto, PageDto, PrioriteDto, RegleDto, StrategieDto, VersionRegleDemandeDto, VersionRegleDto,
} from "../dto/DecisionDto";

export function versPage<D, M>(page: PageDto<D>, convertir: (dto: D) => M): PageDe<M> {
  return { elements: page.elements.map(convertir), page: page.page, totalPages: page.totalPages, total: page.total };
}

export function versAlerte(dto: AlerteDto): Alerte {
  return { id: dto.id, patientId: dto.patientId, regle: dto.regle, strategie: dto.strategie, nature: dto.nature,
    priorite: dto.priorite, etat: dto.etat, estNouvelleDuJour: dto.estNouvelleDuJour, reporteeAu: dto.reporteeAu ?? null,
    motif: dto.motif, suggestion: dto.suggestion, constateLe: dto.constateLe, version: dto.version, lieu: versLieuUsager(dto.lieu) };
}

export function versPriorite(dto: PrioriteDto): Priorite {
  return { code: dto.code, rang: dto.rang, libelles: dto.libelles };
}

export function versStrategie(dto: StrategieDto): Strategie {
  return { code: dto.code, nature: dto.nature, parametres: dto.parametres.map((parametre) => ({ nom: parametre.nom,
    type: parametre.type, estObligatoire: parametre.estObligatoire, minimum: parametre.minimum ?? null,
    maximum: parametre.maximum ?? null })) };
}

function versVersion(dto: VersionRegleDto): VersionRegle {
  return { numero: dto.numero, strategie: dto.strategie, parametres: dto.parametres, priorite: dto.priorite, effetDu: dto.effetDu,
    suggestion: dto.suggestion, delaiRearmementJours: dto.delaiRearmementJours, estActive: dto.estActive, statut: dto.statut,
    redigePar: dto.redigePar ?? null, decidePar: dto.decidePar ?? null, motifRefus: dto.motifRefus ?? null,
    estEnVigueur: dto.estEnVigueur };
}

export function versRegle(dto: RegleDto): RegleDepistage {
  return { id: dto.id, code: dto.code, libelles: dto.libelles, version: dto.version, versions: dto.versions.map(versVersion) };
}

/** Texte bilingue envoyé : le français, et l'anglais s'il est saisi. */
export function versTextes(francais: string, anglais: string): Readonly<Record<string, string>> {
  const textes: Record<string, string> = { "fr-CA": francais.trim() };
  if (anglais.trim() !== "") textes["en-CA"] = anglais.trim();
  return textes;
}

/** Contenu saisi → demande : un nombre illisible ou une date vide sont envoyés nuls, le serveur nomme le champ. */
export function versDemandeVersion(contenu: ContenuSaisi): VersionRegleDemandeDto {
  const delai = Number.parseInt(contenu.delaiRearmementJours, 10);
  return { strategie: contenu.strategie, parametres: contenu.parametres, priorite: contenu.priorite,
    effetDu: contenu.effetDu === "" ? null : contenu.effetDu, suggestion: versTextes(contenu.suggestionFrancais, contenu.suggestionAnglais),
    delaiRearmementJours: Number.isNaN(delai) ? null : delai, estActive: contenu.estActive };
}

/** Paramètres de requête de la liste : seuls les filtres posés, puis la page et sa taille. */
/** Requête de l'API : mêmes paramètres que l'adresse de l'écran, page et taille toujours explicites. */
export function versRequeteAlertes(filtres: FiltresAlertes, page: number, taille: number): string {
  return enRequete([...parametresDesFiltresAlertes(filtres), ["page", String(page)], ["taille", String(taille)]]);
}

export function versOptionsFiltresAlertes(dto: OptionsFiltresAlertesDto): OptionsFiltresAlertes {
  return { unites: dto.unites.map((unite) => ({ id: unite.id, nom: unite.nom, installationNom: unite.installationNom })),
    regles: dto.regles.map((regle) => ({ code: regle.code, libelles: regle.libelles })) };
}
