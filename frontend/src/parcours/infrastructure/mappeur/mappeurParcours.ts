import { CLINIQUE_VIDE, type Clinique, type Readmissions, type Sejour } from "../../domaine/modele/Parcours";
import type { CliniqueDto, ReadmissionsDto, SejourDto } from "../dto/ParcoursDto";

/** Libellés lus de l'API (installations, unités) ; un identifiant inconnu (hors portée, supprimé) reste affiché tel quel. */
export interface Libelles {
  readonly installations: ReadonlyMap<string, string>;
  readonly unites: ReadonlyMap<string, string>;
}

export function versSejour(dto: SejourDto, libelles: Libelles): Sejour {
  const unite = (id: string) => libelles.unites.get(id) ?? id;
  return {
    id: dto.id, installation: libelles.installations.get(dto.installationId) ?? dto.installationId, numeroVisite: dto.numeroVisite,
    admisLe: dto.admisLe, sortiLe: dto.sortiLe ?? null,
    uniteCourante: dto.uniteCouranteId === undefined || dto.uniteCouranteId === null ? null : unite(dto.uniteCouranteId),
    mouvements: dto.mouvements.map((mouvement) => ({ unite: unite(mouvement.uniteId), debut: mouvement.debut, nature: mouvement.nature,
      annuleLe: mouvement.annuleLe ?? null })),
    clinique: versClinique(dto.clinique),
  };
}

/** Contexte clinique (ST-16 a) ; absent ou incomplet : éléments nuls. */
export function versClinique(dto: CliniqueDto | null | undefined): Clinique {
  if (dto === undefined || dto === null) return CLINIQUE_VIDE;
  return { medecin: dto.medecinTraitant ?? null, specialite: dto.specialite ?? null, raison: dto.raisonAdmission ?? null,
    diagnostic: dto.diagnostic === undefined || dto.diagnostic === null ? null : { code: dto.diagnostic.code, libelle: dto.diagnostic.libelle } };
}

/** ST-18 : taux absent (aucun séjour index) rendu null ; l'identifiant du séjour de réadmission n'est pas affiché. */
export function versReadmissions(dto: ReadmissionsDto): Readmissions {
  return { sejoursIndex: dto.sejoursIndex, readmissions: dto.readmissions, taux: dto.taux ?? null, delaiJours: dto.delaiJours,
    page: dto.page, totalPages: dto.totalPages, total: dto.total, elements: dto.elements.map((ligne) => ({ sejourIndex: ligne.sejourIndex,
      visiteIndex: ligne.visiteIndex, sortiLe: ligne.sortiLe, patientId: ligne.patientId, installationReadmission: ligne.installationReadmission ?? null,
      readmisLe: ligne.readmisLe, joursEcart: ligne.joursEcart })) };
}
