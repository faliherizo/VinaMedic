import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { PageAntibiogrammes } from "../../domaine/modele/Antibiogramme";
import type {
  AntibiogrammeCumule, DefinitionParametresCumul, FiltresCumul, FormatExportCumul, OptionsCumul, ParametresCumul,
} from "../../domaine/modele/AntibiogrammeCumule";

/**
 * Antibiogrammes reçus (VM-05, `microbiologie.lire`) et antibiogramme cumulé (VM-14, `microbiologie.cumul.*`). Les paramètres du
 * cumul s'écrivent sur la version lue (ADR 0040) : une version dépassée est refusée en nommant l'auteur de la version courante.
 */
export interface MicrobiologieGateway {
  /** Une page des antibiogrammes de l'usager, réceptions les plus récentes d'abord, toutes versions comprises. */
  listerAntibiogrammes(patient: string, page: number): Promise<PageAntibiogrammes>;
  /** Antibiogramme cumulé du périmètre (CLSI M39), calculé à la lecture. */
  calculerAntibiogrammeCumule(filtres: FiltresCumul): Promise<AntibiogrammeCumule>;
  /** Même calcul, rendu en fichier CSV ou XLSX nommé par le serveur. */
  exporterAntibiogrammeCumule(filtres: FiltresCumul, format: FormatExportCumul): Promise<FichierTelecharge>;
  /** Valeurs proposées aux filtres. */
  lireOptionsCumul(): Promise<OptionsCumul>;
  lireParametresCumul(): Promise<ParametresCumul>;
  definirParametresCumul(definition: DefinitionParametresCumul, version: number): Promise<void>;
}
