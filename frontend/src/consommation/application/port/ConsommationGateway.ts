import type { AntibiotiquesInfection, FenetreInfection } from "../../domaine/modele/AntibiotiquesInfection";
import type { Consommation, DimensionsConsommation, FiltresConsommation } from "../../domaine/modele/Consommation";

/** Consommation des antimicrobiens (VM-07) : indicateurs et dimensions avec `consommation.lire`, usager avec `consommation.usager.lire`. */
export interface ConsommationGateway {
  /** DDD, DOT et LOT de la population filtrée, ventilés selon les axes ; une page des lignes (pagination côté serveur). */
  calculer(filtres: FiltresConsommation): Promise<Consommation>;
  /** Valeurs proposées aux filtres : installations et leurs unités, molécules, classes ATC, voies. */
  lireDimensions(): Promise<DimensionsConsommation>;
  /** Antibiotiques reçus par l'usager avant et pendant l'épisode (EF-26). */
  lireAntibiotiquesInfection(patient: string, fenetre: FenetreInfection): Promise<AntibiotiquesInfection>;
}
