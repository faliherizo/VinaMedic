import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { LaboratoireGateway } from "../laboratoire/application/port/LaboratoireGateway";
import type { CatalogueDisponible, DesignationLaboratoire, ParametresLaboratoire } from "../laboratoire/domaine/modele/Laboratoire";

const CODE = /^[A-Za-z0-9._-]{1,40}$/;

/** Doublure en mémoire : mêmes refus que l'API (400 sur les codes d'observation). */
export class LaboratoireMemoire implements LaboratoireGateway {
  designation: DesignationLaboratoire = { catalogueSpecimensId: null, catalogueOrganismesId: null, codesObservationOrganisme: [] };

  constructor(private readonly catalogues: readonly CatalogueDisponible[] = []) {}

  lireParametres(): Promise<ParametresLaboratoire> {
    return Promise.resolve({ ...this.designation, catalogues: this.catalogues });
  }

  designer(designation: DesignationLaboratoire): Promise<void> {
    const codes = designation.codesObservationOrganisme;
    if (new Set(codes).size !== codes.length || !codes.every((code) => CODE.test(code))) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide",
        [{ champ: "codesObservationOrganisme", code: "laboratoire.parametres.codes-invalides" }]));
    }
    this.designation = designation;
    return Promise.resolve();
  }
}
