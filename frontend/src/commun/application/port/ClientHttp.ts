import type { FichierTelecharge } from "../../domaine/modele/FichierTelecharge";

/** Transport HTTP vers l'API : seuls les adaptateurs de `infrastructure/http` l'utilisent. */
export interface ClientHttp {
  lire<T>(chemin: string): Promise<T>;
  envoyer<T>(chemin: string, corps?: unknown): Promise<T>;
  /** Remplacement (PUT) d'une ressource existante, p. ex. les libellés d'un catalogue. */
  remplacer<T>(chemin: string, corps: unknown): Promise<T>;
  /** Fichier rendu par l'API : lu (GET) sans corps, demandé (POST) avec un corps. */
  telecharger(chemin: string, corps?: unknown): Promise<FichierTelecharge>;
}
