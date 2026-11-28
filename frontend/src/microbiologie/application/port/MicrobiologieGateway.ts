import type { PageAntibiogrammes } from "../../domaine/modele/Antibiogramme";

/** Antibiogrammes reçus (VM-05), lus avec la permission `microbiologie.lire`. */
export interface MicrobiologieGateway {
  /** Une page des antibiogrammes de l'usager, réceptions les plus récentes d'abord, toutes versions comprises. */
  listerAntibiogrammes(patient: string, page: number): Promise<PageAntibiogrammes>;
}
