import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** DDD de référence (OMS) d'une voie, en vigueur à partir de `effetDu` jusqu'à la DDD suivante de la même voie (EF-19). */
export interface Ddd {
  readonly voie: string;
  readonly quantite: number;
  readonly unite: string;
  readonly effetDu: string;
}

/** Période où la molécule est sous surveillance : début inclus, fin exclue ; `null` tant qu'elle est en cours (EF-24). */
export interface PeriodeSurveillance {
  readonly debut: string;
  readonly fin: string | null;
}

/**
 * Antimicrobien du référentiel du tenant (VM-01) : aucune molécule, classe ni voie n'est définie par le logiciel. L'état
 * « sous surveillance » et les DDD en vigueur sont calculés par le serveur à la date du jour ; l'historique est complet.
 * `version` : version lue, renvoyée à la modification (édition concurrente, EF-03, ADR 0040).
 */
export interface Antimicrobien {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly abreviation: string;
  readonly codeAtc: string;
  readonly classeAtc: string;
  readonly estSousSurveillance: boolean;
  readonly dddEnVigueur: readonly Ddd[];
  readonly historiqueDdd: readonly Ddd[];
  readonly surveillances: readonly PeriodeSurveillance[];
  readonly version: number;
}

/** Description saisie : libellé français obligatoire, anglais facultatif (vide = absent), abréviation locale, code ATC. */
export interface DescriptionSaisie {
  readonly libelleFrancais: string;
  readonly libelleAnglais: string;
  readonly abreviation: string;
  readonly codeAtc: string;
}

export interface NouvelAntimicrobien extends DescriptionSaisie {
  readonly code: string;
}

/** DDD saisie telle quelle ; la quantité accepte la virgule décimale (fr-CA). */
export interface DddSaisie {
  readonly voie: string;
  readonly quantite: string;
  readonly unite: string;
  readonly effetDu: string;
}

/** Entrée ou sortie de surveillance, à une date. */
export type ChangementSurveillance = "placement" | "retrait";

/** Valeur proposée d'un catalogue désigné (voie, unité) : code enregistré, libellés affichés. */
export interface OptionCatalogue {
  readonly code: string;
  readonly libelles: Libelles;
}

/** Catalogue du tenant proposé à la désignation (aucun nom n'est figé, ADR 0005). */
export interface CataloguePharmacie {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
}

/** Catalogues désignés pour les voies et les unités ; `null` : rien de désigné (aucune DDD ne peut alors être définie). */
export interface DesignationPharmacie {
  readonly catalogueVoiesId: string | null;
  readonly catalogueUnitesId: string | null;
}

/** Valeurs proposées des catalogues désignés : sélecteurs de voie et d'unité, libellés affichés. */
export interface ChoixDose {
  readonly voies: readonly OptionCatalogue[];
  readonly unites: readonly OptionCatalogue[];
}

/**
 * Paramètres de la pharmacie du tenant (VM-01, ADR 0041) et leur version lue (ADR 0040). `catalogueMedicamentsId` : catalogue
 * désigné pour le rôle `pharmacie.medicament` du référentiel (VM-04, ADR 0042), dont les correspondances traduisent les codes
 * médicament de la source ; il se désigne à part, hors de la version des paramètres.
 */
export interface ParametresPharmacie extends DesignationPharmacie, ChoixDose {
  readonly catalogueMedicamentsId: string | null;
  readonly catalogues: readonly CataloguePharmacie[];
  readonly version: number;
}

/** Une page d'une liste paginée côté serveur (normes §5). */
export interface PageDe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
}
