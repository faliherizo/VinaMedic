/** Codes des refus de saisie : ensemble fermé, chacun traduit par `consommation.erreur.<code>` (EF-01, essai de couverture i18n). */
export type CodeErreurSaisie = "dateRequise" | "dateInvalide" | "periodeInversee" | "periodeTropLongue" | "classeAtcInvalide"
  | "tropDeValeurs" | "joursHorsBornes" | "medecinInvalide";

/** Valeur saisie refusée avant tout appel : champ (nom du filtre ou du paramètre de l'API) et code traduit par l'interface. */
export interface ErreurSaisie {
  readonly champ: string;
  readonly code: CodeErreurSaisie;
}

/** Période de calcul : dates ISO `AAAA-MM-JJ`, jours inclus. */
export interface Periode {
  readonly du: string;
  readonly au: string;
}
