import type { Antibiogramme, PageAntibiogrammes, Sensibilite, VersionAntibiogramme } from "../../domaine/modele/Antibiogramme";
import type { AntibiogrammeDto, PageAntibiogrammesDto, SensibiliteDto, VersionAntibiogrammeDto } from "../dto/AntibiogrammeDto";

function versSensibilite(dto: SensibiliteDto): Sensibilite {
  return {
    antimicrobien: { code: dto.antimicrobien.code, abreviation: dto.antimicrobien.abreviation ?? null, libelles: dto.antimicrobien.libelles },
    interpretation: dto.interpretation, valeur: dto.valeur ?? null, unite: dto.unite ?? null, methode: dto.methode ?? null,
  };
}

function versVersion(dto: VersionAntibiogrammeDto): VersionAntibiogramme {
  return {
    numero: dto.numero, statut: dto.statut, typeSpecimenId: dto.typeSpecimenId, sejourId: dto.sejourId ?? null,
    organisme: { id: dto.organisme.id, code: dto.organisme.code ?? null, libelles: dto.organisme.libelles ?? {} },
    preleveLe: dto.preleveLe, recuLe: dto.recuLe, sensibilites: dto.sensibilites.map(versSensibilite),
  };
}

/** Versions remises par numéro croissant, quel que soit l'ordre reçu : la dernière est toujours la version courante. */
export function versAntibiogramme(dto: AntibiogrammeDto): Antibiogramme {
  return {
    id: dto.id, resultatId: dto.resultatId, identifiantSource: dto.identifiantSource, numeroIsolat: dto.numeroIsolat,
    versions: dto.versions.map(versVersion).sort((a, b) => a.numero - b.numero),
  };
}

export function versPageAntibiogrammes(dto: PageAntibiogrammesDto): PageAntibiogrammes {
  return { elements: dto.elements.map(versAntibiogramme), page: dto.page, totalPages: dto.totalPages, total: dto.total };
}
