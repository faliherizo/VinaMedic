import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { CriteresRapport, FormatExport, ModeleRapport, SaisieModeleRapport, TableauRapport, TypeRapport } from "../../domaine/modele/Rapport";

/** Rapports (VM-15) : exécuter et exporter avec `rapport.executer` ; administrer les modèles avec `rapport.modeles.administrer`. */
export interface RapportGateway {
  listerTypes(): Promise<readonly TypeRapport[]>;
  /** Rapport ad hoc en temps réel (EF-05) ; au-delà de 2 000 lignes, refusé (422), jamais tronqué. */
  executer(criteres: CriteresRapport): Promise<TableauRapport>;
  /** Le même rapport en fichier (EF-06). */
  exporter(criteres: CriteresRapport, format: FormatExport): Promise<FichierTelecharge>;
  listerModeles(): Promise<readonly ModeleRapport[]>;
  creerModele(saisie: SaisieModeleRapport): Promise<void>;
  /** Sur la version lue (If-Match) : 409 nommant l'auteur si le modèle a changé entre-temps. */
  modifierModele(id: string, saisie: SaisieModeleRapport, version: number): Promise<void>;
  /** Rapport préconfiguré sur sa période résolue au jour de l'exécution. */
  executerModele(id: string): Promise<TableauRapport>;
}
