import type { DefinitionMotDePasse, DemandeReinitialisation, IdentifiantsLocaux, PolitiqueMotDePasse } from "../../domaine/modele/ConnexionLocale";

/**
 * Connexion par compte local (VM-02, ADR 0039) : routes publiques, appelées sans session. Un refus de connexion ne dit jamais si
 * l'organisation, le compte ou le mot de passe est en cause.
 */
export interface ConnexionLocaleGateway {
  /** Ouvre une session locale ; rend le jeton signé par la plateforme, manipulé comme celui de la démonstration. */
  ouvrirSession(identifiants: IdentifiantsLocaux): Promise<string>;
  /** Demande un lien de réinitialisation ; toujours accepté, que le compte existe ou non. */
  demanderReinitialisation(demande: DemandeReinitialisation): Promise<void>;
  /** Définit le mot de passe par le jeton du lien ; chaque règle non respectée est nommée dans l'erreur. */
  definirMotDePasse(definition: DefinitionMotDePasse): Promise<void>;
  /** Politique annoncée avant la saisie ; une organisation inconnue reçoit la politique par défaut. */
  politique(organisation: string): Promise<PolitiqueMotDePasse>;
}
