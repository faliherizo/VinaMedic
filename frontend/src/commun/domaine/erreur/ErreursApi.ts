/** Erreur d'un champ renvoyée par l'API : chemin et code stable, traduit par le client. */
export interface ErreurDeChamp {
  readonly champ: string;
  readonly code: string;
}

/** Problème RFC 9457 reçu de l'API ; le `code` est traduit côté client, jamais le titre affiché tel quel. */
export class ErreurApi extends Error {
  constructor(
    readonly statut: number,
    readonly code: string,
    readonly erreurs: readonly ErreurDeChamp[] = [],
  ) {
    super(code);
    this.name = "ErreurApi";
  }

  erreurDuChamp(champ: string): string | undefined {
    return this.erreurs.find((erreur) => erreur.champ === champ)?.code;
  }
}
