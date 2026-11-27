import type { DesignationLaboratoire, ParametresLaboratoire } from "../../domaine/modele/Laboratoire";

/** Paramètres du laboratoire du tenant (ST-01 bis, UI-35). */
export interface LaboratoireGateway {
  lireParametres(): Promise<ParametresLaboratoire>;
  designer(designation: DesignationLaboratoire): Promise<void>;
}
