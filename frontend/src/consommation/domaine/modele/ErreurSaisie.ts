/** Valeur saisie refusée avant tout appel : champ (nom du filtre ou du paramètre de l'API) et code traduit par l'interface. */
export interface ErreurSaisie {
  readonly champ: string;
  readonly code: string;
}

/** Période de calcul : dates ISO `AAAA-MM-JJ`, jours inclus. */
export interface Periode {
  readonly du: string;
  readonly au: string;
}
