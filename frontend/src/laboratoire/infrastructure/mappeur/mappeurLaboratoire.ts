import type { DesignationLaboratoire, ParametresLaboratoire } from "../../domaine/modele/Laboratoire";
import type { DesignationLaboratoireDto, ParametresLaboratoireDto } from "../dto/LaboratoireDto";

export function versParametres(dto: ParametresLaboratoireDto): ParametresLaboratoire {
  return { catalogueSpecimensId: dto.catalogueSpecimensId ?? null, catalogueOrganismesId: dto.catalogueOrganismesId ?? null,
    codesObservationOrganisme: dto.codesObservationOrganisme, catalogues: dto.catalogues };
}

/** Un catalogue non désigné (`null`) n'est pas transmis : l'API retire alors sa désignation. */
export function versDemandeDesignation(designation: DesignationLaboratoire): DesignationLaboratoireDto {
  return {
    ...(designation.catalogueSpecimensId === null ? {} : { catalogueSpecimensId: designation.catalogueSpecimensId }),
    ...(designation.catalogueOrganismesId === null ? {} : { catalogueOrganismesId: designation.catalogueOrganismesId }),
    codesObservationOrganisme: designation.codesObservationOrganisme,
  };
}
