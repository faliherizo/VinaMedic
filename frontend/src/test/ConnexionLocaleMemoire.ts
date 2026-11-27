import type { ConnexionLocaleGateway } from "../identite/application/port/ConnexionLocaleGateway";
import type { DefinitionMotDePasse, DemandeReinitialisation, IdentifiantsLocaux, PolitiqueMotDePasse } from "../identite/domaine/modele/ConnexionLocale";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import { jetonDeTest } from "./ConnexionMemoire";

/** Jeton de lien accepté par la doublure ; tout autre est expiré, déjà utilisé ou inconnu. */
export const JETON_LIEN_VALIDE = "lien-valide";

/**
 * Doublure de la connexion locale : un compte connu par organisation et identifiant, même refus pour tout le reste (anti-énumération),
 * politique réduite à la longueur, la majuscule et le chiffre, chaque règle non respectée nommée comme le fait l'API.
 */
export class ConnexionLocaleMemoire implements ConnexionLocaleGateway {
  comptes = new Map<string, string>([["cisss/mtremblay", "Secret-123"]]);
  longueurMinimale = 10;
  readonly demandes: DemandeReinitialisation[] = [];
  readonly definitions: DefinitionMotDePasse[] = [];

  ouvrirSession({ organisation, identifiant, motDePasse }: IdentifiantsLocaux): Promise<string> {
    if (this.comptes.get(`${organisation}/${identifiant}`) !== motDePasse) {
      return Promise.reject(new ErreurApi(401, "identite.connexion.refusee", []));
    }
    return Promise.resolve(jetonDeTest({ sub: identifiant, locataire: "tenant-a" }));
  }

  /** L'organisation « panne » simule une API indisponible. */
  demanderReinitialisation(demande: DemandeReinitialisation): Promise<void> {
    if (demande.organisation === "panne") return Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));
    this.demandes.push(demande);
    return Promise.resolve();
  }

  /** Les jetons « panne-reseau » et « panne-api » simulent un réseau coupé et une API en erreur. */
  definirMotDePasse(definition: DefinitionMotDePasse): Promise<void> {
    this.definitions.push(definition);
    if (definition.jeton === "panne-reseau") return Promise.reject(new TypeError("Failed to fetch"));
    if (definition.jeton === "panne-api") return Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));
    if (definition.jeton !== JETON_LIEN_VALIDE) return Promise.reject(new ErreurApi(422, "identite.reinitialisation.lien-invalide", []));
    const erreurs = [
      definition.motDePasse.length < this.longueurMinimale ? "longueur-minimale" : null,
      /\p{Lu}/u.test(definition.motDePasse) ? null : "majuscule",
      /\d/u.test(definition.motDePasse) ? null : "chiffre",
    ].filter((regle) => regle !== null).map((regle) => ({ champ: "motDePasse", code: `identite.mot-de-passe.${regle}` }));
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", erreurs));
    return Promise.resolve();
  }

  /** L'organisation « panne » simule une API indisponible. */
  politique(organisation: string): Promise<PolitiqueMotDePasse> {
    if (organisation === "panne") return Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));
    return Promise.resolve({ longueurMinimale: this.longueurMinimale });
  }
}
