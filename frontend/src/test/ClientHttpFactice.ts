import type { ClientHttp } from "../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";

/** Client HTTP factice : répond selon le chemin, mémorise les appels (chemin, corps) ; un remplacement (PUT) est préfixé « PUT ». */
export class ClientHttpFactice implements ClientHttp {
  readonly appels: { chemin: string; corps?: unknown }[] = [];

  constructor(private readonly reponses: Readonly<Record<string, (corps?: unknown) => unknown>>) {}

  lire<T>(chemin: string): Promise<T> {
    return this.repondre<T>(chemin);
  }

  envoyer<T>(chemin: string, corps?: unknown): Promise<T> {
    return this.repondre<T>(chemin, corps);
  }

  remplacer<T>(chemin: string, corps: unknown): Promise<T> {
    return this.repondre<T>(`PUT ${chemin}`, corps);
  }

  /** La réponse du chemin est le texte du fichier, nommé d'après le dernier segment du chemin. */
  async telecharger(chemin: string, corps?: unknown): Promise<FichierTelecharge> {
    const texte = await this.repondre<string>(chemin, corps);
    return { nom: chemin.split("/").at(-1) ?? chemin, contenu: new Blob([texte]) };
  }

  private repondre<T>(chemin: string, corps?: unknown): Promise<T> {
    this.appels.push({ chemin, corps });
    const reponse = this.reponses[chemin];
    if (reponse === undefined) return Promise.reject(new Error(`Chemin inattendu : ${chemin}`));
    try {
      return Promise.resolve(reponse(corps) as T);
    } catch (erreur) {
      return Promise.reject(erreur instanceof Error ? erreur : new Error(String(erreur)));
    }
  }
}
